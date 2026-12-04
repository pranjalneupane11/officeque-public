package edu.ysu.officeque.web;

import java.time.LocalDateTime;
import java.util.List;
import edu.ysu.officeque.domain.AppointmentStatus;
import edu.ysu.officeque.domain.HourMode;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.AppointmentService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    private final AccountService accounts;

    public AppointmentController(AppointmentService service, AccountService accounts) {
        this.service = service;
        this.accounts = accounts;
    }

    public record AppointmentRequest(Long facultyId, LocalDateTime startTime, LocalDateTime endTime, String topic,
                                     HourMode mode) { }

    @PostMapping
    public ResponseEntity<Views.AppointmentReceipt> request(@RequestBody AppointmentRequest body, Authentication auth) {
        UserAccount me = accounts.requireRole(accounts.current(auth), Role.STUDENT);
        if (body.facultyId() == null) throw new IllegalArgumentException("Faculty ID is required");
        return ResponseEntity.status(HttpStatus.CREATED).body(service.request(me.getId(), body.facultyId(),
                body.startTime(), body.endTime(), body.topic(), body.mode()));
    }

    @GetMapping
    public List<Views.AppointmentView> list(Authentication auth) {
        return service.list(accounts.current(auth));
    }

    public record Decision(AppointmentStatus status, String note) { }

    @PatchMapping("/{id}/status")
    public Views.AppointmentView decide(@PathVariable long id, @RequestBody Decision body, Authentication auth) {
        return service.changeStatus(accounts.current(auth), id, body.status(), body.note());
    }
}
