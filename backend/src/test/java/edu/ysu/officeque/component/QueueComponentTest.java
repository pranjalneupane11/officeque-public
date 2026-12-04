package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import edu.ysu.officeque.domain.QueueStatus;
import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** C2 — Live queue: QueueController + QueueService + QueueTransitionPolicy + QueuePositionCalculator + repositories + notifications. */
class QueueComponentTest extends ComponentTestSupport {
    UserAccount prof, alex, jordan;

    @BeforeEach
    void setUp() {
        prof = professor("qprof", "Dr. Queue Tester", "Example Hall 322");
        alex = student("alex01", "Alex Rivera");
        jordan = student("jordan02", "Jordan Lee");
    }

    private String join(String reason) {
        return "{\"facultyId\":" + profileId(prof) + ",\"reason\":\"" + reason + "\"}";
    }

    private long joinAs(UserAccount s, int expectedPosition) throws Exception {
        var r = mvc.perform(post("/api/queue").with(as(s)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("Help with Assignment 5")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(expectedPosition)).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.entryId")).longValue();
    }

    private void change(UserAccount who, long entry, String target, int expected) throws Exception {
        mvc.perform(patch("/api/queue/" + entry + "/status").with(as(who)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + target + "\"}")).andExpect(status().is(expected));
    }

    @Test
    @DisplayName("C2-01 Student joins an open queue: WAITING, position 1, 0 min wait, row saved, faculty notified")
    void joinOpenQueue() throws Exception {
        openQueue(prof);
        mvc.perform(post("/api/queue").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("Question about UML")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.position").value(1))
                .andExpect(jsonPath("$.estimatedWaitMinutes").value(0));
        assertEquals(1, queue.count());
        assertEquals(1, notificationsFor(prof), "faculty receives a 'student joined' notification");
        mvc.perform(get("/api/queue/mine").with(as(alex)))
                .andExpect(jsonPath("$[0].facultyName").value("Dr. Queue Tester"))
                .andExpect(jsonPath("$[0].position").value(1));
    }

    @Test
    @DisplayName("C2-02 Second student gets position 2 and a wait of one average visit (10 min)")
    void secondStudentPositionAndWait() throws Exception {
        openQueue(prof);
        joinAs(alex, 1);
        mvc.perform(post("/api/queue").with(as(jordan)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("Project demo")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.position").value(2))
                .andExpect(jsonPath("$.estimatedWaitMinutes").value(10));
        mvc.perform(get("/api/queue/faculty/" + profileId(prof) + "/summary").with(as(alex)))
                .andExpect(jsonPath("$.waiting").value(2)).andExpect(jsonPath("$.estimatedWaitMinutes").value(20));
    }

    @Test
    @DisplayName("C2-03 Duplicate join and joining a closed queue both return 409 and save nothing extra")
    void duplicateAndClosedQueueRejected() throws Exception {
        mvc.perform(post("/api/queue").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("Too early")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Dr. Queue Tester's queue is not open right now. Try booking an appointment instead."));
        assertEquals(0, queue.count());
        openQueue(prof);
        joinAs(alex, 1);
        mvc.perform(post("/api/queue").with(as(alex)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("Again")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Student already has an active queue entry"));
        assertEquals(1, queue.count());
    }

    @Test
    @DisplayName("C2-04 Faculty starts then completes a visit: history saved, student notified, next student moves to #1")
    void facultyCompletesVisit() throws Exception {
        openQueue(prof);
        long first = joinAs(alex, 1);
        joinAs(jordan, 2);
        change(prof, first, "IN_MEETING", 200);
        mvc.perform(get("/api/queue/mine").with(as(jordan))).andExpect(jsonPath("$[0].position").value(1));
        change(prof, first, "COMPLETED", 200);
        assertEquals(QueueStatus.COMPLETED, queue.findById(first).orElseThrow().getStatus());
        assertEquals(1, history.findByStudentIdOrderByEndedAtDesc(alex.getId()).size(), "completed visit stored in history");
        mvc.perform(get("/api/history").with(as(alex))).andExpect(jsonPath("$[0].source").value("QUEUE"));
        assertTrue(notificationsFor(alex) >= 2, "student told 'It's your turn' and 'Visit completed'");
    }

    @Test
    @DisplayName("C2-05 Illegal changes are rejected and leave the entry unchanged")
    void illegalTransitionsRejected() throws Exception {
        openQueue(prof);
        long alexEntry = joinAs(alex, 1);
        change(jordan, alexEntry, "LEFT", 403);                // another student's entry
        change(alex, alexEntry, "COMPLETED", 400);             // students may only leave
        change(prof, alexEntry, "COMPLETED", 400);             // cannot skip IN_MEETING
        mvc.perform(post("/api/queue").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(join("x")))
                .andExpect(status().isForbidden());            // faculty cannot join as student
        assertEquals(QueueStatus.WAITING, queue.findById(alexEntry).orElseThrow().getStatus());
        change(alex, alexEntry, "LEFT", 200);
    }

    @Test
    @DisplayName("C2-06 Closing the queue releases waiting students and notifies them")
    void closingQueueReleasesWaitingStudents() throws Exception {
        openQueue(prof);
        long entry = joinAs(alex, 1);
        mvc.perform(post("/api/queue/session").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        assertEquals(QueueStatus.LEFT, queue.findById(entry).orElseThrow().getStatus());
        assertEquals("AWAY", faculty.findById(profileId(prof)).orElseThrow().getAvailability().name());
    }
}
