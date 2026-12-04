package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import edu.ysu.officeque.OfficeQueApplication;
import edu.ysu.officeque.domain.*;
import edu.ysu.officeque.repository.*;
import edu.ysu.officeque.service.AppointmentService;
import edu.ysu.officeque.service.BusinessConflictException;
import edu.ysu.officeque.service.QueueService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * C8 — Reliability and stored data. Unlike the other component tests these are NOT wrapped in a rollback
 * transaction: each service call commits on its own, exactly as in production, so real database row locks,
 * concurrency and persistence across a restart are exercised. A dedicated in-memory database keeps them
 * isolated from the other tests.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:officeque_reliability;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class ReliabilityComponentTest {
    static final int THREADS = 8;

    @Autowired AppointmentService appointmentService;
    @Autowired QueueService queueService;
    @Autowired UserAccountRepository users;
    @Autowired FacultyProfileRepository faculty;
    @Autowired AppointmentRepository appointments;
    @Autowired QueueEntryRepository queue;
    @Autowired OfficeHourSessionRepository sessions;
    @Autowired NotificationRepository notifications;

    FacultyProfile prof;
    List<UserAccount> students = new ArrayList<>();

    @BeforeEach
    void setUp() {
        UserAccount account = users.save(new UserAccount("rprof@ysu.edu", "x", "Dr. Reliability", Role.FACULTY, null));
        FacultyProfile p = new FacultyProfile("Dr. Reliability", "Professor", "CSIT", account.getEmail(), null, "Example Hall 300", "#9E1B32");
        p.setUserId(account.getId());
        prof = faculty.save(p);
        for (int i = 0; i < THREADS; i++) {
            students.add(users.save(new UserAccount("load" + i + "@student.ysu.edu", "x", "Load Student " + i, Role.STUDENT, null)));
        }
    }

    @AfterEach
    void cleanUp() {
        notifications.deleteAll();
        appointments.deleteAll();
        queue.deleteAll();
        sessions.deleteAll();
        faculty.deleteAll();
        users.deleteAll();
    }

    /** Starts all tasks at the same instant and returns how many succeeded and how many hit a 409 conflict. */
    private int[] race(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> results = new ArrayList<>();
        for (Callable<Object> t : tasks) results.add(pool.submit(() -> { start.await(); return t.call(); }));
        start.countDown();
        int ok = 0, conflict = 0;
        for (Future<Object> f : results) {
            try { f.get(); ok++; }
            catch (java.util.concurrent.ExecutionException e) {
                if (e.getCause() instanceof BusinessConflictException) conflict++; else throw e;
            }
        }
        pool.shutdown();
        return new int[]{ok, conflict};
    }

    @Test
    @DisplayName("C8-01 Eight students request the same slot at the same instant: exactly one booking is saved")
    void concurrentBookingsForSameSlot() throws Exception {
        LocalDateTime start = LocalDate.now().plusDays(7).with(TemporalAdjusters.next(DayOfWeek.TUESDAY)).atTime(14, 0);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (UserAccount s : students) {
            tasks.add(() -> appointmentService.request(s.getId(), prof.getId(), start, start.plusMinutes(30), "Race", HourMode.IN_PERSON));
        }
        int[] r = race(tasks);
        assertEquals(1, r[0], "exactly one request succeeds");
        assertEquals(THREADS - 1, r[1], "every other request gets the 409 conflict");
        assertEquals(1, appointments.count(), "only one row is stored");
    }

    @Test
    @DisplayName("C8-02 One student double-submits Join queue eight times at once: exactly one active entry")
    void concurrentDuplicateQueueJoins() throws Exception {
        sessions.save(new OfficeHourSession(prof.getId(), true));
        UserAccount s = students.get(0);
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) tasks.add(() -> queueService.join(s.getId(), prof.getId(), null, "Double click"));
        int[] r = race(tasks);
        assertEquals(1, r[0]);
        assertEquals(THREADS - 1, r[1]);
        assertEquals(1, queue.count());
        // and eight different students joining together get distinct positions 1..8
        queue.deleteAll();
        List<Callable<Object>> many = new ArrayList<>();
        for (UserAccount st : students) many.add(() -> queueService.join(st.getId(), prof.getId(), null, "Help"));
        assertEquals(THREADS, race(many)[0]);
        var positions = students.stream().map(st -> queueService.mine(st.getId()).get(0).position()).sorted().toList();
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8), positions);
    }

    @Test
    @DisplayName("C8-03 Data written by one run of the application is still there after a full restart (file database)")
    void dataSurvivesRestart() throws Exception {
        Path dir = Files.createTempDirectory("officeque-restart");
        String[] args = {
                "--server.port=0", "--spring.profiles.active=demo",
                "--spring.datasource.url=jdbc:h2:file:" + dir.resolve("db").toString().replace('\\', '/'),
                "--spring.jpa.hibernate.ddl-auto=update", "--officeque.files.path=" + dir.resolve("uploads")};
        long announcementsBefore;
        try (ConfigurableApplicationContext first = new SpringApplicationBuilder(OfficeQueApplication.class).run(args)) {
            var repo = first.getBean(AnnouncementRepository.class);
            var profs = first.getBean(FacultyProfileRepository.class);
            long facultyId = profs.findAllByOrderByNameAsc().get(0).getId();
            repo.save(new Announcement(facultyId, "Persistence check", "Written before restart",
                    AnnouncementCategory.GENERAL, AnnouncementPriority.NORMAL, null, false));
            announcementsBefore = repo.count();
        }
        try (ConfigurableApplicationContext second = new SpringApplicationBuilder(OfficeQueApplication.class).run(args)) {
            var repo = second.getBean(AnnouncementRepository.class);
            assertEquals(announcementsBefore, repo.count(), "no rows lost and the demo seed did not run twice");
            assertTrue(repo.findAll().stream().anyMatch(a -> a.getTitle().equals("Persistence check")));
            assertEquals(16, second.getBean(UserAccountRepository.class).count(), "seeded accounts are not duplicated");
        }
    }
}
