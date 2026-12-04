package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

/** C1 — Authentication and accounts: AuthController + Spring Security + AccountService + BCrypt + repository. */
class AuthenticationComponentTest extends ComponentTestSupport {

    private String json(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    @Test
    @DisplayName("C1-01 Student registers with a YSU address, gets a session and a BCrypt-hashed password")
    void registerCreatesStudentSessionAndHashedPassword() throws Exception {
        var result = mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Taylor Brooks\",\"email\":\"TBrooks07@Student.YSU.edu\",\"password\":\"Penguin2026\",\"program\":\"B.S. CS\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.email").value("tbrooks07@student.ysu.edu"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Taylor Brooks"));
        UserAccount saved = users.findByEmailIgnoreCase("tbrooks07@student.ysu.edu").orElseThrow();
        assertTrue(saved.getPasswordHash().startsWith("$2"), "password must be stored as a BCrypt hash");
        assertNotEquals("Penguin2026", saved.getPasswordHash());
    }

    @Test
    @DisplayName("C1-02 Registration rejects non-YSU, faculty-domain and weak-password requests without saving")
    void registrationRejectsInvalidInput() throws Exception {
        long before = users.count();
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Sam Lee\",\"email\":\"sam.lee@gmail.com\",\"password\":\"Penguin2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Use your YSU email address (@student.ysu.edu or @ysu.edu)"));
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Sam Lee\",\"email\":\"slee@ysu.edu\",\"password\":\"Penguin2026\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Sam Lee\",\"email\":\"slee01@student.ysu.edu\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Password must be at least 8 characters"));
        assertEquals(before, users.count(), "no account may be created by a rejected registration");
    }

    @Test
    @DisplayName("C1-03 Wrong password returns 401; the fifth failure locks the address (429) even for the right password")
    void wrongPasswordThenLockout() throws Exception {
        student("lockout01", "Lock Out");
        for (int i = 1; i <= 4; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content(json("lockout01@student.ysu.edu", "wrong-" + i)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Incorrect email or password"));
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("lockout01@student.ysu.edu", "wrong-5")))
                .andExpect(status().isTooManyRequests());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("lockout01@student.ysu.edu", PASSWORD)))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("C1-04 Login creates a session; logout invalidates it so protected APIs return 401")
    void loginThenLogout() throws Exception {
        student("logout01", "Log Out");
        var login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(json("logout01@student.ysu.edu", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/api/dashboard").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").with(csrf()).session(session)).andExpect(status().isNoContent());
        assertTrue(session.isInvalid(), "logout must invalidate the server session");
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        assertNotNull(users.findByEmailIgnoreCase("logout01@student.ysu.edu").orElseThrow().getLastLoginAt());
    }

    @Test
    @DisplayName("C1-05 Requests without a session or without a CSRF token are refused")
    void unauthenticatedAndCsrfProtection() throws Exception {
        mvc.perform(get("/api/faculty")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Please sign in to continue"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("anyone@student.ysu.edu", PASSWORD)))
                .andExpect(status().isForbidden());
    }
}
