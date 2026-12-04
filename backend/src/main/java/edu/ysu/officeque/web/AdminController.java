package edu.ysu.officeque.web;

import java.util.List;
import java.util.Map;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.repository.AnnouncementRepository;
import edu.ysu.officeque.repository.AppointmentRepository;
import edu.ysu.officeque.repository.DirectMessageRepository;
import edu.ysu.officeque.repository.QueueEntryRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Account administration. Admins see counts, never message content. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AccountService accounts;
    private final UserAccountRepository users;
    private final AppointmentRepository appointments;
    private final QueueEntryRepository queue;
    private final AnnouncementRepository announcements;
    private final DirectMessageRepository messages;

    public AdminController(AccountService accounts, UserAccountRepository users, AppointmentRepository appointments,
                           QueueEntryRepository queue, AnnouncementRepository announcements,
                           DirectMessageRepository messages) {
        this.accounts = accounts;
        this.users = users;
        this.appointments = appointments;
        this.queue = queue;
        this.announcements = announcements;
        this.messages = messages;
    }

    private void admin(Authentication auth) {
        accounts.requireRole(accounts.current(auth), Role.ADMIN);
    }

    @GetMapping("/users")
    public List<Views.AccountView> users(Authentication auth) {
        admin(auth);
        return accounts.listAccounts();
    }

    public record ActiveRequest(boolean active) { }

    @PatchMapping("/users/{id}/active")
    public Views.AccountView active(@PathVariable long id, @RequestBody ActiveRequest body, Authentication auth) {
        admin(auth);
        return accounts.setActive(accounts.current(auth), id, body.active());
    }

    @PostMapping("/users/{id}/reset-password")
    public Views.TempPassword reset(@PathVariable long id, Authentication auth) {
        admin(auth);
        return accounts.resetPassword(id);
    }
    public record StudentRequest(
        String fullName,
        String email,
        String program) {
}

@PostMapping("/students")
public ResponseEntity<Views.TempPassword> student(
        @RequestBody StudentRequest body,
        Authentication auth) {

    admin(auth);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(accounts.createStudent(
            body.fullName(),
            body.email(),
            body.program()
        ));
}
    public record FacultyRequest(String fullName, String email, String title, String department, String office) { }

    @PostMapping("/faculty")
    public ResponseEntity<Views.TempPassword> faculty(@RequestBody FacultyRequest body, Authentication auth) {
        admin(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(accounts.createFaculty(body.fullName(), body.email(),
                body.title(), body.department(), body.office()));
    }

    @GetMapping("/stats")
    public Map<String, Long> stats(Authentication auth) {
        admin(auth);
        return Map.of("students", users.countByRole(Role.STUDENT), "faculty", users.countByRole(Role.FACULTY),
                "admins", users.countByRole(Role.ADMIN), "appointments", appointments.count(),
                "queueVisits", queue.count(), "announcements", announcements.count(), "messages", messages.count());
    }
}
