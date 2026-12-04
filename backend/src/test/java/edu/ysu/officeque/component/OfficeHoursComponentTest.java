package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** C6 — Faculty directory and office hours: DirectoryController + DirectoryService + OfficeHourRepository + notifications. */
class OfficeHoursComponentTest extends ComponentTestSupport {
    UserAccount prof, other, alex;

    @BeforeEach
    void setUp() {
        prof = professor("hprof", "Dr. Hours Tester", "Example Hall 322");
        other = professor("hother", "Dr. Other Hours", "Example Hall 326");
        alex = student("alex41", "Alex Rivera");
    }

    private String hour(String day, String start, String end) {
        return "{\"dayOfWeek\":\"" + day + "\",\"startTime\":\"" + start + "\",\"endTime\":\"" + end + "\",\"mode\":\"IN_PERSON\",\"location\":\"Example Hall 322\"}";
    }

    @Test
    @DisplayName("C6-01 Faculty posts office hours: saved, shown on the public profile, and students are notified")
    void postHoursVisibleAndNotified() throws Exception {
        mvc.perform(post("/api/faculty/me/hours").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("TUESDAY", "14:00", "16:00")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.dayOfWeek").value("TUESDAY"));
        mvc.perform(get("/api/faculty/" + profileId(prof)).with(as(alex)))
                .andExpect(jsonPath("$.hours.length()").value(1))
                .andExpect(jsonPath("$.hours[0].startTime").value("14:00:00"))
                .andExpect(jsonPath("$.card.office").value("Example Hall 322"));
        assertEquals(1, notificationsFor(alex));
    }

    @Test
    @DisplayName("C6-02 Invalid (end before start) and overlapping blocks are rejected")
    void invalidAndOverlapRejected() throws Exception {
        mvc.perform(post("/api/faculty/me/hours").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("MONDAY", "16:00", "14:00")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("End time must be after the start time"));
        mvc.perform(post("/api/faculty/me/hours").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("MONDAY", "14:00", "15:00")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/faculty/me/hours").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("MONDAY", "14:30", "15:30")))
                .andExpect(status().isConflict());
        assertEquals(1, hours.count());
    }

    @Test
    @DisplayName("C6-03 Students cannot edit schedules and faculty cannot delete another professor's block")
    void scheduleAuthorization() throws Exception {
        mvc.perform(post("/api/faculty/me/hours").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("FRIDAY", "10:00", "11:00")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/faculty/me/hours").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(hour("FRIDAY", "10:00", "11:00")))
                .andExpect(status().isCreated());
        long id = hours.findAll().get(0).getId();
        mvc.perform(delete("/api/faculty/me/hours/" + id).with(as(other)).with(csrf())).andExpect(status().isForbidden());
        assertEquals(1, hours.count());
        mvc.perform(delete("/api/faculty/me/hours/" + id).with(as(prof)).with(csrf())).andExpect(status().isNoContent());
        assertEquals(0, hours.count());
    }

    @Test
    @DisplayName("C6-04 Directory search finds faculty by course and room; availability updates are reflected")
    void searchAndAvailability() throws Exception {
        mvc.perform(put("/api/faculty/me/profile").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"office\":\"Example Hall 322\",\"courses\":\"CSIS 5801 Software Engineering\",\"visitMinutes\":8}")).andExpect(status().isOk());
        mvc.perform(patch("/api/faculty/me/availability").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"availability\":\"BUSY\",\"statusMessage\":\"Back at 3:30\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/faculty?search=csis 5801").with(as(alex)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Dr. Hours Tester"))
                .andExpect(jsonPath("$[0].availability").value("BUSY"))
                .andExpect(jsonPath("$[0].queue.visitMinutes").value(8));
        mvc.perform(get("/api/faculty?search=326").with(as(alex))).andExpect(jsonPath("$[0].name").value("Dr. Other Hours"));
    }
}
