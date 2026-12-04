
package edu.ysu.officeque.component;

import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.repository.UserAccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:production_security;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "officeque.files.path=${java.io.tmpdir}/officeque-production-tests",
    "officeque.admin.email=officeque-test-admin@ysu.edu",
    "officeque.admin.password=TestOnlySecure2026!",
    "OFFICEQUE_ADMIN_EMAIL=officeque-test-admin@ysu.edu",
    "OFFICEQUE_ADMIN_PASSWORD=TestOnlySecure2026!"
})
@AutoConfigureMockMvc
@ActiveProfiles("production")
class ProductionSecurityComponentTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserAccountRepository users;

    @Autowired
    PasswordEncoder encoder;

    @Test
    void productionHasNoDemoAccounts() {
        assertEquals(0, users.countByRole(Role.STUDENT));
        assertEquals(0, users.countByRole(Role.FACULTY));
        assertEquals(1, users.countByRole(Role.ADMIN));
    }

    @Test
    void adminPasswordIsHashed() {
        var admin = users.findByEmailIgnoreCase(
            "officeque-test-admin@ysu.edu"
        ).orElseThrow();

        assertNotEquals(
            "TestOnlySecure2026!",
            admin.getPasswordHash()
        );

        assertTrue(encoder.matches(
            "TestOnlySecure2026!",
            admin.getPasswordHash()
        ));
    }

    @Test
    void demoModeIsDisabled() throws Exception {
        mvc.perform(get("/api/auth/config"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.demoMode").value(false));
    }

    @Test
    void publicRegistrationIsBlocked() throws Exception {
        mvc.perform(post("/api/auth/register")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "fullName": "Security Test Student",
                  "email": "securitytest@student.ysu.edu",
                  "password": "SecureTest2026!",
                  "program": "Computer Science"
                }
                """))
            .andExpect(status().isForbidden());

        assertFalse(users.existsByEmailIgnoreCase(
            "securitytest@student.ysu.edu"
        ));
    }

    @Test
    void anonymousDashboardAccessIsBlocked() throws Exception {
        mvc.perform(get("/api/dashboard"))
            .andExpect(status().isUnauthorized());
    }
}
