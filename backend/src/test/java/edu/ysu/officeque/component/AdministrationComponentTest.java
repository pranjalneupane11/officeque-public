package edu.ysu.officeque.component;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** C7 — Administration: AdminController + AccountService + URL role rules + login check of the active flag. */
class AdministrationComponentTest extends ComponentTestSupport {

    @Test
    @DisplayName("C7-01 Admin creates a faculty account; the temporary password signs in as FACULTY with a directory profile")
    void createFacultyAccount() throws Exception {
        UserAccount admin = admin();
        var r = mvc.perform(post("/api/admin/faculty").with(as(admin)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Dr. New Hire\",\"email\":\"nhire@ysu.edu\",\"title\":\"Lecturer\",\"office\":\"Example Hall 300\"}"))
                .andExpect(status().isCreated()).andReturn();
        String temp = JsonPath.read(r.getResponse().getContentAsString(), "$.temporaryPassword");
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nhire@ysu.edu\",\"password\":\"" + temp + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("FACULTY")).andExpect(jsonPath("$.facultyId").isNumber());
        mvc.perform(post("/api/admin/faculty").with(as(admin)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Bad\",\"email\":\"bad01@student.ysu.edu\"}")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("C7-02 Students and faculty are refused every admin endpoint (403)")
    void nonAdminsForbidden() throws Exception {
        UserAccount s = student("plain51", "Plain Student");
        UserAccount f = professor("plainf", "Dr. Plain", "Example Hall 301");
        mvc.perform(get("/api/admin/users").with(as(s))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/stats").with(as(f))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/admin/users/" + s.getId() + "/active").with(as(f)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("C7-03 Deactivated student is refused at sign-in and on requests from an existing session")
    void deactivateBlocksAccess() throws Exception {
        UserAccount admin = admin();
        UserAccount s = student("leaving52", "Leaving Student");
        mvc.perform(patch("/api/admin/users/" + s.getId() + "/active").with(as(admin)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}")).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"leaving52@student.ysu.edu\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("This account has been deactivated. Contact the OfficeQue administrator."));
        mvc.perform(get("/api/dashboard").with(as(s))).andExpect(status().isForbidden());
        mvc.perform(patch("/api/admin/users/" + admin.getId() + "/active").with(as(admin)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}")).andExpect(status().isConflict());
    }
}
