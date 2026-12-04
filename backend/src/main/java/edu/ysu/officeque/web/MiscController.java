package edu.ysu.officeque.web;

import java.util.List;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.HistoryService;
import edu.ysu.officeque.service.NotificationService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Notifications and visit history. */
@RestController
@RequestMapping("/api")
public class MiscController {
    private final NotificationService notifications;
    private final HistoryService history;
    private final AccountService accounts;

    public MiscController(NotificationService notifications, HistoryService history, AccountService accounts) {
        this.notifications = notifications;
        this.history = history;
        this.accounts = accounts;
    }

    @GetMapping("/notifications")
    public Views.NotificationList notifications(Authentication auth) {
        return notifications.list(accounts.current(auth).getId());
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Void> read(@PathVariable long id, Authentication auth) {
        notifications.markRead(accounts.current(auth).getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Void> readAll(Authentication auth) {
        notifications.markAllRead(accounts.current(auth).getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/history")
    public List<Views.HistoryView> history(Authentication auth) {
        return history.forUser(accounts.current(auth));
    }
}
