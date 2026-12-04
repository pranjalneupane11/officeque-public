package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import com.jayway.jsonpath.JsonPath;
import edu.ysu.officeque.domain.AppointmentStatus;
import edu.ysu.officeque.domain.HourMode;
import edu.ysu.officeque.domain.OfficeHour;
import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** C3 — Appointments: AppointmentController + AppointmentService + time/conflict/transition policies + slots + notifications. */
class AppointmentComponentTest extends ComponentTestSupport {
    UserAccount prof, other, alex, jordan;
    LocalDate day = LocalDate.now().plusDays(7).with(TemporalAdjusters.next(DayOfWeek.TUESDAY));

    @BeforeEach
    void setUp() {
        prof = professor("aprof", "Dr. Appointment Tester", "Example Hall 318");
        other = professor("oprof", "Dr. Other Faculty", "Example Hall 320");
        alex = student("alex11", "Alex Rivera");
        jordan = student("jordan12", "Jordan Lee");
    }

    private String body(String start, String end) {
        return "{\"facultyId\":" + profileId(prof) + ",\"startTime\":\"" + day + "T" + start + ":00\",\"endTime\":\"" + day + "T" + end
                + ":00\",\"topic\":\"Final report review\",\"mode\":\"IN_PERSON\"}";
    }

    private long request(UserAccount s, String start, String end) throws Exception {
        var r = mvc.perform(post("/api/appointments").with(as(s)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(start, end)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.appointmentId")).longValue();
    }

    @Test
    @DisplayName("C3-01 Valid request is saved as PENDING, listed for both parties and the faculty member is notified")
    void validRequestPending() throws Exception {
        request(alex, "14:00", "14:30");
        assertEquals(1, appointments.count());
        assertEquals(1, notificationsFor(prof));
        mvc.perform(get("/api/appointments").with(as(prof)))
                .andExpect(jsonPath("$[0].studentName").value("Alex Rivera"))
                .andExpect(jsonPath("$[0].topic").value("Final report review"));
        mvc.perform(get("/api/appointments").with(as(alex))).andExpect(jsonPath("$[0].facultyName").value("Dr. Appointment Tester"));
    }

    @Test
    @DisplayName("C3-02 Overlapping request is blocked (409) but a back-to-back slot is accepted")
    void overlapBlockedAdjacentAccepted() throws Exception {
        request(alex, "14:00", "14:30");
        mvc.perform(post("/api/appointments").with(as(jordan)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body("14:15", "14:45")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("This appointment time is no longer available. Please select another time."));
        assertEquals(1, appointments.count());
        request(jordan, "14:30", "15:00");
        assertEquals(2, appointments.count());
    }

    @Test
    @DisplayName("C3-03 Invalid times (end before start, past date, over 60 min) return 400 and save nothing")
    void invalidTimesRejected() throws Exception {
        mvc.perform(post("/api/appointments").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body("14:30", "14:00")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("End time must follow start time"));
        mvc.perform(post("/api/appointments").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body("13:00", "14:30")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Appointment cannot exceed 60 minutes"));
        mvc.perform(post("/api/appointments").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facultyId\":" + profileId(prof) + ",\"startTime\":\"2024-01-09T14:00:00\",\"endTime\":\"2024-01-09T14:30:00\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Appointment must start in the future"));
        assertEquals(0, appointments.count());
    }

    @Test
    @DisplayName("C3-04 Owning faculty confirms (student notified); another faculty member gets 403")
    void facultyConfirmsOtherFacultyForbidden() throws Exception {
        long id = request(alex, "14:00", "14:30");
        mvc.perform(patch("/api/appointments/" + id + "/status").with(as(other)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}")).andExpect(status().isForbidden());
        mvc.perform(patch("/api/appointments/" + id + "/status").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\",\"note\":\"Bring your draft\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED")).andExpect(jsonPath("$.facultyNote").value("Bring your draft"));
        assertEquals(AppointmentStatus.CONFIRMED, appointments.findById(id).orElseThrow().getStatus());
        assertEquals(1, notificationsFor(alex));
        mvc.perform(patch("/api/appointments/" + id + "/status").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}")).andExpect(status().isBadRequest()); // students may only cancel
    }

    @Test
    @DisplayName("C3-05 Slot finder splits posted hours and marks the booked slot unavailable")
    void slotsReflectBookings() throws Exception {
        hours.save(new OfficeHour(profileId(prof), DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0), HourMode.IN_PERSON, "Example Hall 318", null));
        request(alex, "14:00", "14:30");
        mvc.perform(get("/api/faculty/" + profileId(prof) + "/slots?date=" + day + "&minutes=30").with(as(jordan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].available").value(false))
                .andExpect(jsonPath("$[1].available").value(true));
    }

    @Test
    @DisplayName("C3-06 Student cancels; the slot is released and a completed appointment is written to history")
    void cancelReleasesSlotAndCompleteWritesHistory() throws Exception {
        long id = request(alex, "14:00", "14:30");
        mvc.perform(patch("/api/appointments/" + id + "/status").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}")).andExpect(status().isOk());
        long again = request(jordan, "14:00", "14:30");
        mvc.perform(patch("/api/appointments/" + again + "/status").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}")).andExpect(status().isOk());
        mvc.perform(patch("/api/appointments/" + again + "/status").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}")).andExpect(status().isOk());
        assertEquals(1, history.findByStudentIdOrderByEndedAtDesc(jordan.getId()).size());
    }
}
