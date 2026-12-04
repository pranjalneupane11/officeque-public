package edu.ysu.officeque.web;

import java.util.List;
import java.util.Map;
import edu.ysu.officeque.domain.ActorRole;
import edu.ysu.officeque.domain.QueueStatus;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.QueueService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/queue")
public class QueueController {
    private final QueueService queue;
    private final AccountService accounts;

    public QueueController(QueueService queue, AccountService accounts) {
        this.queue = queue;
        this.accounts = accounts;
    }

    public record JoinRequest(Long facultyId, Long sessionId, String reason) { }

    @PostMapping
    public ResponseEntity<Views.QueueReceipt> join(@RequestBody JoinRequest body, Authentication auth) {
        UserAccount me = accounts.requireRole(accounts.current(auth), Role.STUDENT);
        if (body.facultyId() == null) throw new IllegalArgumentException("Choose a faculty member");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(queue.join(me.getId(), body.facultyId(), body.sessionId(), body.reason()));
    }

    @GetMapping("/mine")
    public List<Views.MyQueueEntry> mine(Authentication auth) {
        return queue.mine(accounts.requireRole(accounts.current(auth), Role.STUDENT).getId());
    }

    @GetMapping("/faculty/{facultyId}/summary")
    public Views.QueueSummary summary(@PathVariable long facultyId) {
        return queue.summary(facultyId);
    }

    @GetMapping("/console")
    public Views.QueueConsole console(Authentication auth) {
        return queue.console(accounts.facultyIdOf(accounts.current(auth)));
    }

    public record SessionRequest(boolean active, String location) { }

    @PostMapping("/session")
    public Views.QueueSummary session(@RequestBody SessionRequest body, Authentication auth) {
        long facultyId = accounts.facultyIdOf(accounts.current(auth));
        return body.active() ? queue.openSession(facultyId, body.location()) : queue.closeSession(facultyId);
    }

    public record StatusChange(QueueStatus status) { }

    @PatchMapping("/{id}/status")
    public Map<String, String> status(@PathVariable long id, @RequestBody StatusChange body, Authentication auth) {
        if (body.status() == null) throw new IllegalArgumentException("Status is required");
        UserAccount me = accounts.current(auth);
        if (me.getRole() == Role.FACULTY) {
            queue.changeStatus(id, body.status(), ActorRole.FACULTY, accounts.facultyIdOf(me));
        } else if (me.getRole() == Role.STUDENT) {
            queue.changeStatus(id, body.status(), ActorRole.STUDENT, me.getId());
        } else {
            throw new SecurityException("Only students and faculty use the queue");
        }
        return Map.of("status", body.status().name());
    }
}
