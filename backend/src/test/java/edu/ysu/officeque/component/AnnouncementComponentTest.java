package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import com.jayway.jsonpath.JsonPath;
import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** C4 — Announcements: AnnouncementController + AnnouncementService + FileStorageService + notifications + ownership checks. */
class AnnouncementComponentTest extends ComponentTestSupport {
    UserAccount prof, other, alex, jordan;
    static final byte[] PDF = "%PDF-1.4\n% OfficeQue test syllabus\n".getBytes(StandardCharsets.US_ASCII);

    @BeforeEach
    void setUp() {
        prof = professor("nprof", "Dr. Notice Poster", "Example Hall 322");
        other = professor("nother", "Dr. Someone Else", "Example Hall 330");
        alex = student("alex21", "Alex Rivera");
        jordan = student("jordan22", "Jordan Lee");
    }

    private long publish(String title, boolean pinned) throws Exception {
        var r = mvc.perform(multipart("/api/announcements").file(new MockMultipartFile("file", "Final-Project-Rubric.pdf", "application/pdf", PDF))
                        .param("title", title).param("body", "Slides due Nov 30, report due Dec 4.")
                        .param("category", "ASSIGNMENT").param("priority", "URGENT").param("course", "CSIS 5801")
                        .param("pinned", String.valueOf(pinned)).with(as(prof)).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.facultyName").value("Dr. Notice Poster"))
                .andExpect(jsonPath("$.attachment.name").value("Final-Project-Rubric.pdf")).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    @DisplayName("C4-01 Faculty publishes an urgent, pinned notice with a PDF; every student is notified and can download it")
    void publishWithAttachmentNotifiesAndDownloads() throws Exception {
        mvc.perform(post("/api/announcements").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Older notice\",\"body\":\"Regular update\"}")).andExpect(status().isCreated());
        publish("Final project deadlines", true);
        mvc.perform(get("/api/announcements").with(as(alex)))
                .andExpect(jsonPath("$[0].title").value("Final project deadlines"))
                .andExpect(jsonPath("$[0].pinned").value(true))
                .andExpect(jsonPath("$[0].priority").value("URGENT"));
        assertEquals(2, notificationsFor(alex));
        assertEquals(2, notificationsFor(jordan));
        long fileId = files.findAll().get(0).getId();
        var bytes = mvc.perform(get("/api/files/" + fileId).with(as(jordan))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PDF, bytes);
    }

    @Test
    @DisplayName("C4-02 Students cannot post (403) and blank titles are rejected (400) without saving")
    void studentAndInvalidRejected() throws Exception {
        mvc.perform(post("/api/announcements").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Hack\",\"body\":\"No\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/announcements").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"   \",\"body\":\"Body\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Title is required"));
        assertEquals(0, announcements.count());
        assertEquals(0, notificationsFor(alex));
    }

    @Test
    @DisplayName("C4-03 Only the author can edit or delete; filters by category and search work")
    void ownershipAndFilters() throws Exception {
        long id = publish("Exam review session", false);
        mvc.perform(put("/api/announcements/" + id).with(as(other)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Changed\",\"body\":\"x\"}")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/announcements/" + id).with(as(other)).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(put("/api/announcements/" + id).with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Exam review moved to Webex\",\"body\":\"Same time, online.\",\"category\":\"EXAM\",\"priority\":\"IMPORTANT\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updatedAt").isNotEmpty());
        mvc.perform(get("/api/announcements?category=EXAM&search=webex").with(as(alex))).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/announcements?category=CANCELLATION").with(as(alex))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/announcements/" + id).with(as(prof)).with(csrf())).andExpect(status().isNoContent());
        assertEquals(0, announcements.count());
    }
}
