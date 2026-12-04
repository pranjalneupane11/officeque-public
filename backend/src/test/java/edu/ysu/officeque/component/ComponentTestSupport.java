package edu.ysu.officeque.component;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.OfficeHourSession;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared set-up for component tests. Each test runs the real Spring Security filter chain, controllers,
 * services, policies and JPA repositories against an in-memory H2 database, inside a transaction that is
 * rolled back afterwards, so tests never affect each other or the local demo database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class ComponentTestSupport {
    static final String PASSWORD = "Secret2026";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository users;
    @Autowired FacultyProfileRepository faculty;
    @Autowired OfficeHourRepository hours;
    @Autowired OfficeHourSessionRepository sessions;
    @Autowired QueueEntryRepository queue;
    @Autowired AppointmentRepository appointments;
    @Autowired AnnouncementRepository announcements;
    @Autowired DirectMessageRepository messages;
    @Autowired SharedFileRepository files;
    @Autowired NotificationRepository notifications;
    @Autowired MeetingRecordRepository history;
    @Autowired PasswordEncoder encoder;

    UserAccount student(String local, String name) {
        return users.save(new UserAccount(local + "@student.ysu.edu", encoder.encode(PASSWORD), name, Role.STUDENT, "B.S. Computer Science"));
    }

    UserAccount admin() {
        return users.save(new UserAccount("test.admin@ysu.edu", encoder.encode(PASSWORD), "Test Admin", Role.ADMIN, null));
    }

    /** Creates a faculty login plus its directory profile and returns the account. */
    UserAccount professor(String local, String name, String office) {
        UserAccount account = users.save(new UserAccount(local + "@ysu.edu", encoder.encode(PASSWORD), name, Role.FACULTY, null));
        FacultyProfile p = new FacultyProfile(name, "Professor", "Computer Science and Information Technology",
                account.getEmail(), null, office, "#9E1B32");
        p.setUserId(account.getId());
        p = faculty.save(p);
        account.setFacultyProfileId(p.getId());
        return users.save(account);
    }

    long profileId(UserAccount prof) { return prof.getFacultyProfileId(); }

    OfficeHourSession openQueue(UserAccount prof) {
        return sessions.save(new OfficeHourSession(prof.getFacultyProfileId(), true));
    }

    static RequestPostProcessor as(UserAccount u) {
        return user(u.getEmail()).roles(u.getRole().name());
    }

    long notificationsFor(UserAccount u) {
        return notifications.findTop40ByUserIdOrderByCreatedAtDescIdDesc(u.getId()).size();
    }
}
