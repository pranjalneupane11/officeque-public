package edu.ysu.officeque.web;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** One request that powers the role-specific home screen. */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final AccountService accounts;
    private final QueueService queue;
    private final AppointmentService appointments;
    private final AnnouncementService announcements;
    private final MessagingService messaging;
    private final DirectoryService directory;
    private final NotificationService notifications;
    private final Clock clock;

    public DashboardController(AccountService accounts, QueueService queue, AppointmentService appointments,
                               AnnouncementService announcements, MessagingService messaging,
                               DirectoryService directory, NotificationService notifications, Clock clock) {
        this.accounts = accounts;
        this.queue = queue;
        this.appointments = appointments;
        this.announcements = announcements;
        this.messaging = messaging;
        this.directory = directory;
        this.notifications = notifications;
        this.clock = clock;
    }

    @GetMapping
    public Map<String, Object> dashboard(Authentication auth) {
        UserAccount me = accounts.current(auth);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("unreadMessages", messaging.unread(me));
        out.put("unreadNotifications", notifications.list(me.getId()).unread());
        out.put("announcements", announcements.list(null, null, null).stream().limit(4).toList());
        LocalDateTime now = LocalDateTime.now(clock);
        List<Views.AppointmentView> mine = me.getRole() == Role.ADMIN ? List.of() : appointments.list(me);
        List<Views.AppointmentView> upcoming = mine.stream()
                .filter(a -> (a.status().equals("PENDING") || a.status().equals("CONFIRMED")) && a.endTime().isAfter(now))
                .sorted((a, b) -> a.startTime().compareTo(b.startTime()))
                .limit(5).toList();
        out.put("upcomingAppointments", upcoming);
        if (me.getRole() == Role.STUDENT) {
            out.put("queue", queue.mine(me.getId()));
            out.put("openQueues", directory.search(null, null).stream().filter(c -> c.queue().active()).limit(6).toList());
        } else if (me.getRole() == Role.FACULTY) {
            long fid = accounts.facultyIdOf(me);
            out.put("console", queue.console(fid));
            out.put("pendingRequests", mine.stream().filter(a -> a.status().equals("PENDING")).count());
            LocalDate today = now.toLocalDate();
            out.put("todayAppointments", mine.stream().filter(a -> a.status().equals("CONFIRMED")
                    && a.startTime().toLocalDate().equals(today)).count());
            out.put("profile", directory.detail(fid));
        }
        return out;
    }
}
