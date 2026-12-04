package edu.ysu.officeque.service;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;

import java.time.DayOfWeek;
import java.time.LocalTime;
import edu.ysu.officeque.domain.Announcement;
import edu.ysu.officeque.domain.AnnouncementCategory;
import edu.ysu.officeque.domain.AnnouncementPriority;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.HourMode;
import edu.ysu.officeque.domain.OfficeHour;
import edu.ysu.officeque.domain.OfficeHourSession;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.domain.Availability;
import edu.ysu.officeque.repository.AnnouncementRepository;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.OfficeHourRepository;
import edu.ysu.officeque.repository.OfficeHourSessionRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fictional demo data for isolated local evaluation. Names, contact addresses and locations are illustrative.
 * Every seeded account shares a test-only password; never enable this profile on a public server.
 */
@Component
@Profile("demo & !production")
public class DataSeeder implements CommandLineRunner {
    public static final String DEMO_PASSWORD = "OfficeQue2026";
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String DEPT = "Computer Science and Information Technology";

    private final UserAccountRepository users;
    private final FacultyProfileRepository faculty;
    private final OfficeHourRepository hours;
    private final OfficeHourSessionRepository sessions;
    private final AnnouncementRepository announcements;
    private final PasswordEncoder encoder;
    private String hash;

    public DataSeeder(UserAccountRepository users, FacultyProfileRepository faculty, OfficeHourRepository hours,
                      OfficeHourSessionRepository sessions, AnnouncementRepository announcements,
                      PasswordEncoder encoder) {
        this.users = users;
        this.faculty = faculty;
        this.hours = hours;
        this.sessions = sessions;
        this.announcements = announcements;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) return;
        hash = encoder.encode(DEMO_PASSWORD);

        users.save(new UserAccount("oqdemo.admin@ysu.edu", hash, "OfficeQue Administrator", Role.ADMIN, null));
        student("oqdemo.student01@student.ysu.edu", "Demo Student One", "B.S. Computer Science");
        student("oqdemo.student02@student.ysu.edu", "Demo Student Two", "B.S. Computer Science");
        student("oqdemo.student03@student.ysu.edu", "Demo Student Three", "B.S. Computer Science");

        FacultyProfile biswas = prof("Dr. Avery North", "Assistant Professor", "oqdemo.faculty01@ysu.edu", null,
                "Example Hall 322", "#9E1B32", "Additional hours by appointment only.",
                "CSIS 5801 Software Engineering | T-TH 8:00–9:15 AM, 9:30–10:45 AM, 11:00 AM–12:15 PM | Demo Hall 1112\n"
                        + "CSCI 4890 Capstone\nCSCI 6990 Computer Projects\nCSCI 6996 Independent Study\nCSCI 6999 Thesis");
        hour(biswas, TUESDAY, 14, 0, 16, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(biswas, THURSDAY, 14, 0, 15, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(biswas, WEDNESDAY, 14, 0, 16, 0, HourMode.VIRTUAL, "Webex");

        FacultyProfile jones = prof("Prof. Jordan Sample", "Faculty", "oqdemo.faculty02@ysu.edu", null,
                "Example Hall 308", "#2F5D8A", "In-person hours are by appointment. Virtual by appointment on Tuesday and Thursday.",
                "CSIS 3722 | T-TH 12:30–1:45 PM | Example Hall 350\nCSIS 3723 | M-W 5:10–6:25 PM, 6:35–7:50 PM | Example Hall 103\n"
                        + "CSIS 3758 | M-W-F 12:00–12:50 PM | Example Hall 306\nCSIS 3782 | M-W 1:00–2:50 PM | Example Hall 306\n"
                        + "CSIS 3784 | T-TH 10:00–11:50 AM | Example Hall 306\nCSIS 5723 | M-W 6:35–7:50 PM | Example Hall 103\nCSCI 4890 Computer Projects");
        for (DayOfWeek d : new DayOfWeek[]{MONDAY, WEDNESDAY}) {
            hour(jones, d, 11, 0, 12, 0, HourMode.BY_APPOINTMENT, "Example Hall 308");
            hour(jones, d, 15, 15, 16, 30, HourMode.BY_APPOINTMENT, "Example Hall 308");
        }
        hour(jones, FRIDAY, 11, 0, 12, 0, HourMode.BY_APPOINTMENT, "Example Hall 308");

        prof("Dr. Riley Demo", "Professor", "oqdemo.faculty03@ysu.edu", null, "Example Hall 334", "#3C7A5A",
                "Office hours by appointment. Email oqdemo.faculty03@ysu.edu to arrange a time.",
                "CSCI 4890 Capstone\nCSCI 6990 Computer Projects\nCSCI 6996 Independent Study\nCSCI 6999 Thesis\nSTEM 6990 Graduate Internships");

        FacultyProfile kramer = prof("Dr. Casey West", "Computer Science Coordinator", "oqdemo.faculty04@ysu.edu", null,
                "Example Hall 326 & Sample Hall 4126", "#8A5A2F", "Additional hours on Discord Wednesday 3:00–4:00 PM.",
                "CSIS 3700 | TH 5:35–7:50 PM | Example Hall 338\nCSIS 3700L | Tue 5:35–7:50 PM | Example Hall 350\nCSCI 5801 | Online\n"
                        + "CSCI 5870 | M-F 3:00–4:15 PM, M-W-F 2:00–2:50 PM | Example Hall 103\nCSCI 6999 Thesis\nCSCI 4890 Capstone");
        for (DayOfWeek d : new DayOfWeek[]{MONDAY, TUESDAY, THURSDAY, FRIDAY}) {
            hour(kramer, d, 16, 30, 17, 30, HourMode.IN_PERSON, "Example Hall 326");
        }
        hour(kramer, WEDNESDAY, 15, 0, 16, 0, HourMode.VIRTUAL, "Discord");
        hour(kramer, MONDAY, 13, 0, 14, 0, HourMode.BY_APPOINTMENT, "Example Hall 326");

        FacultyProfile gilliland = prof("Dr. Robin Sample", "Faculty", "oqdemo.faculty05@ysu.edu", null,
                "Example Hall 318", "#5B4A8A", null,
                "CSIS 3755 | M-W 2:30–3:45 PM, T-TH 2:30–3:45 PM | Example Hall 337\nCSIS 3756 | Online\n"
                        + "CSIS 3757 | T-TH 6:35–7:50 PM | Example Hall 356\nCSIS 3790 Undergraduate Research Project\n"
                        + "CSCI 6990 Computer Projects\nCSCI 6996 Independent Study\nCSCI 6999 Thesis\nCSCI 4890 Computer Projects");
        hour(gilliland, MONDAY, 14, 0, 16, 0, HourMode.IN_PERSON, "Example Hall 318");
        hour(gilliland, WEDNESDAY, 14, 0, 16, 0, HourMode.IN_PERSON, "Example Hall 318");
        hour(gilliland, TUESDAY, 13, 0, 17, 0, HourMode.VIRTUAL, "Webex");

        FacultyProfile whil = prof("Dr. Taylor Demo", "Faculty", "oqdemo.faculty06@ysu.edu", null, "Example Hall 322",
                "#2F7A7A", "Additional hours by appointment only: Mon 10–11 AM, Tue 4–5 PM, Fri 11 AM–12 PM and 3–4 PM.",
                "CSCI 4851 | T-TH 11:00 AM–12:15 PM | Example Hall 350\nCSCI 6951 | T-TH 11:00 AM–12:15 PM | Example Hall 350\n"
                        + "CSIS 2610 | M-W 8:15–9:30 AM | Example Hall 103\nCSIS 2610L | F 8:00–9:50 AM | Example Hall 350\n"
                        + "CSIS 3731 | M-W 5:10–6:25 PM | Example Hall 337\nCSCI 4890 Computer Projects\nCSCI 6990 Computer Projects");
        hour(whil, MONDAY, 14, 0, 16, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(whil, TUESDAY, 12, 0, 14, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(whil, WEDNESDAY, 11, 0, 13, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(whil, WEDNESDAY, 15, 0, 17, 0, HourMode.IN_PERSON, "Example Hall 322");
        hour(whil, MONDAY, 10, 0, 11, 0, HourMode.BY_APPOINTMENT, "Example Hall 322");
        hour(whil, TUESDAY, 16, 0, 17, 0, HourMode.BY_APPOINTMENT, "Example Hall 322");
        hour(whil, FRIDAY, 11, 0, 12, 0, HourMode.BY_APPOINTMENT, "Example Hall 322");
        hour(whil, FRIDAY, 15, 0, 16, 0, HourMode.BY_APPOINTMENT, "Example Hall 322");

        FacultyProfile yu = prof("Dr. Morgan Sample", "Graduate School Coordinator", "oqdemo.faculty07@ysu.edu", null,
                "Example Hall 316", "#7A2F5D", "Additional online hours by appointment only.",
                "CSCI 3710 | Online\nCSCI 4871 | M-W 9:00–10:15 AM | Demo Hall 1112\nCSCI 6971 | M-W 9:00–10:15 AM | Demo Hall 1112\n"
                        + "CSCI 6991 | M-W 3:00–4:15 PM | Demo Hall 1112\nCSIS 3722 | Web-based\nCSCI 6993 Internship");
        hour(yu, MONDAY, 10, 15, 12, 45, HourMode.IN_PERSON, "Example Hall 316");
        hour(yu, WEDNESDAY, 10, 15, 12, 45, HourMode.IN_PERSON, "Example Hall 316");
        hour(yu, THURSDAY, 13, 30, 15, 30, HourMode.BY_APPOINTMENT, "Online");

        FacultyProfile jiang = prof("Prof. Quinn Example", "Faculty", "oqdemo.faculty08@ysu.edu", null, "Example Hall 320",
                "#4A6A2F", "Virtual via Teams/Zoom (link on syllabus). Virtual by appointment: schedule one day ahead.",
                "CSCI 5806 | Web-based\nCSIS 3700 | M-W 10:00–11:15 AM | Example Hall 338\nCSIS 3700L | F 10:00–11:50 AM | Example Hall 350\n"
                        + "CSIS 3740 | M-W 12:00–1:50 PM | Sample Hall 132\nCSCI 4890 Computer Projects");
        hour(jiang, WEDNESDAY, 14, 0, 15, 0, HourMode.VIRTUAL, "Teams / Zoom");
        hour(jiang, FRIDAY, 12, 0, 14, 0, HourMode.VIRTUAL, "Teams / Zoom");

        prof("Dr. Cameron Demo", "Department Chair / IT Coordinator", "oqdemo.faculty09@ysu.edu", null,
                "Example Hall 339A / Sample Hall 4010", "#2F4A7A", "In person or Webex, by appointment (Example Hall 339A).", null);

        prof("Alex Sample", "Faculty", "oqdemo.faculty10@ysu.edu", null, "Example Hall 314", "#6A4A2F",
                "Monday–Friday, upon request.",
                "CSIS 3701 | T-TH 5:10–6:25 PM | Example Hall 103\nCSIS 2605 | M-W 2:00–2:50 PM | Example Hall 356\nCSIS 2605L | M-W 3:00–3:50 PM | Example Hall 350");

        FacultyProfile hughes = prof("Drew Example", "Faculty", "oqdemo.faculty11@ysu.edu", null, "Example Hall 333", "#3A5A6A",
                null, "CSIS 3750 | M-W 5:10–6:25 PM | Example Hall 350");
        hour(hughes, TUESDAY, 16, 30, 17, 0, HourMode.IN_PERSON, "Example Hall 333");

        prof("Blair Demo", "Faculty", "oqdemo.faculty12@ysu.edu", null, "Example Hall 332", "#5A3A6A",
                "Office hours have not been posted yet. Send a message to arrange a meeting.",
                "CSIS 1595 | M 5:10–6:25 PM | Example Hall 356\nCSIS 1595L | W 5:10–6:25 PM | Example Hall 350\n"
                        + "CSIS 2610 | T-TH 1:00–2:15 PM, 3:00–4:15 PM | Example Hall 337 / 352\nCSIS 2610L | T 2:25–4:15 PM, T-TH 4:30–5:20 PM | Example Hall 350");

        // Live demo state: Dr. North's queue is open; Dr. Casey is marked busy.
        sessions.save(new OfficeHourSession(biswas.getId(), true));
        biswas.setAvailability(Availability.AVAILABLE);
        biswas.setStatusMessage("Office hours open in Example Hall 322");
        kramer.setAvailability(Availability.BUSY);
        kramer.setStatusMessage("Teaching CSCI 5870");

        announcements.save(new Announcement(biswas.getId(), "Final project deliverables",
                "Presentation slides (15 slides maximum) are due November 30, 2026 at 11:59 PM ET. "
                        + "The final report PDF, GitHub repository link and final branch are due December 4, 2026 at 11:59 PM ET. "
                        + "Be ready to demonstrate your working system.",
                AnnouncementCategory.ASSIGNMENT, AnnouncementPriority.IMPORTANT, "CSIS 5801", true));
        announcements.save(new Announcement(biswas.getId(), "Fall 2026 office hours",
                "Tuesday 2:00–4:00 PM and Thursday 2:00–3:00 PM in Example Hall 322; Wednesday 2:00–4:00 PM on Webex. "
                        + "Additional hours by appointment only — use OfficeQue to request a time.",
                AnnouncementCategory.OFFICE_HOURS, AnnouncementPriority.NORMAL, "CSIS 5801", false));
        announcements.save(new Announcement(kramer.getId(), "Wednesday hours on Discord",
                "In addition to in-person hours in Example Hall 326, I hold office hours on Discord on Wednesdays from 3:00 to 4:00 PM.",
                AnnouncementCategory.OFFICE_HOURS, AnnouncementPriority.NORMAL, null, false));

        log.info("OfficeQue demo data loaded: {} accounts, {} faculty. ", users.count(), faculty.count());
    }

    private void student(String email, String name, String program) {
        users.save(new UserAccount(email, hash, name, Role.STUDENT, program));
    }

    private FacultyProfile prof(String name, String title, String email, String phone, String office, String color,
                                String note, String courses) {
        UserAccount account = users.save(new UserAccount(email, hash, name, Role.FACULTY, null));
        FacultyProfile p = new FacultyProfile(name, title, DEPT, email, phone, office, color);
        p.setUserId(account.getId());
        p.setOfficeHoursNote(note);
        p.setCourses(courses);
        p = faculty.save(p);
        account.setFacultyProfileId(p.getId());
        return p;
    }

    private void hour(FacultyProfile f, DayOfWeek day, int sh, int sm, int eh, int em, HourMode mode, String where) {
        hours.save(new OfficeHour(f.getId(), day, LocalTime.of(sh, sm), LocalTime.of(eh, em), mode, where, null));
    }
}
