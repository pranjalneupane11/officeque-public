
package edu.ysu.officeque.component;

import edu.ysu.officeque.repository.UserAccountRepository;
import edu.ysu.officeque.service.BrevoEmailService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:otp_security;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "officeque.files.path=${java.io.tmpdir}/officeque-otp-tests",
    "OFFICEQUE_ADMIN_EMAIL=otp-test-admin@ysu.edu",
    "OFFICEQUE_ADMIN_PASSWORD=TestOnlySecure2026!",
    "OFFICEQUE_OTP_ENABLED=true",
    "OFFICEQUE_OTP_SECRET=test-only-secret-not-for-production-2026"
})
@AutoConfigureMockMvc
@ActiveProfiles("production")
class EmailVerificationComponentTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    UserAccountRepository users;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    BrevoEmailService mail;

    private ResultActions requestCode(String email)
            throws Exception {

        return mvc.perform(post("/api/auth/otp/send")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(
                        Map.of("email", email))));
    }

    private String issueCode(String email)
            throws Exception {

        requestCode(email)
                .andExpect(status().isOk());

        ArgumentCaptor<String> captor =
                ArgumentCaptor.forClass(String.class);

        verify(mail).sendVerificationCode(
                eq(email), captor.capture());

        String code = captor.getValue();

        assertTrue(code.matches("[0-9]{6}"));

        return code;
    }

    private ResultActions register(
            String email, String code) throws Exception {

        return mvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of(
                        "fullName", "OTP Test Student",
                        "email", email,
                        "password", "SecureTest2026!",
                        "program", "Computer Science",
                        "code", code
                ))));
    }

    @Test
    void otpConfigurationIsEnabled() throws Exception {

        mvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otpEnabled").value(true))
                .andExpect(jsonPath("$.demoMode").value(false));
    }

    @Test
    void otpRequestRequiresCsrfToken() throws Exception {

        mvc.perform(post("/api/auth/otp/send")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "email": "csrfotp@student.ysu.edu"
                    }
                    """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(mail);
    }

    @Test
    void nonStudentEmailIsRejected() throws Exception {

        requestCode("example@gmail.com")
                .andExpect(status().isBadRequest());

        requestCode("example@ysu.edu")
                .andExpect(status().isBadRequest());

        verifyNoInteractions(mail);
    }

    @Test
    void registrationWithoutVerificationIsRejected()
            throws Exception {

        String email = "nootp@student.ysu.edu";

        register(email, "123456")
                .andExpect(status().isBadRequest());

        assertFalse(users.existsByEmailIgnoreCase(email));
    }

    @Test
    void validCodeCreatesAccountAndCannotBeReused()
            throws Exception {

        String email = "validotp@student.ysu.edu";
        String code = issueCode(email);

        register(email, code)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        assertTrue(users.existsByEmailIgnoreCase(email));

        register(email, code)
                .andExpect(status().isBadRequest());
    }

    @Test
    void incorrectCodeIsRejected() throws Exception {

        String email = "wrongotp@student.ysu.edu";
        String code = issueCode(email);

        String wrongCode =
                code.equals("000000") ? "111111" : "000000";

        register(email, wrongCode)
                .andExpect(status().isBadRequest());

        assertFalse(users.existsByEmailIgnoreCase(email));
    }

    @Test
    void fiveIncorrectAttemptsInvalidateCode()
            throws Exception {

        String email = "lockedotp@student.ysu.edu";
        String code = issueCode(email);

        String wrongCode =
                code.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            register(email, wrongCode)
                    .andExpect(status().isBadRequest());
        }

        register(email, code)
                .andExpect(status().isBadRequest());

        assertFalse(users.existsByEmailIgnoreCase(email));
    }

    @Test
    void expiredCodeIsRejected() throws Exception {

        String email = "expiredotp@student.ysu.edu";
        String code = issueCode(email);

        jdbc.update(
                "UPDATE email_verifications "
                + "SET expires_at = ? WHERE email = ?",
                Timestamp.from(Instant.now().minusSeconds(1)),
                email
        );

        register(email, code)
                .andExpect(status().isBadRequest());

        assertFalse(users.existsByEmailIgnoreCase(email));
    }

    @Test
    void immediateResendIsRateLimited() throws Exception {

        String email = "resendotp@student.ysu.edu";

        issueCode(email);

        requestCode(email)
                .andExpect(status().isTooManyRequests());

        verify(mail, times(1))
                .sendVerificationCode(eq(email), anyString());
    }

    @Test
    void codeCannotVerifyAnotherEmail() throws Exception {

        String email = "originalotp@student.ysu.edu";
        String other = "differentotp@student.ysu.edu";

        String code = issueCode(email);

        register(other, code)
                .andExpect(status().isBadRequest());

        assertFalse(users.existsByEmailIgnoreCase(other));
    }
}
