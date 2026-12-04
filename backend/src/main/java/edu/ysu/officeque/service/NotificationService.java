package edu.ysu.officeque.service;

import java.util.List;
import java.util.NoSuchElementException;
import edu.ysu.officeque.domain.Notification;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.repository.NotificationRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserAccountRepository users;

    public NotificationService(NotificationRepository notifications, UserAccountRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @Transactional
    public void notify(Long userId, String title, String message, String link) {
        if (userId == null) return;
        String text = message == null ? "" : message.length() > 380 ? message.substring(0, 380) + "…" : message;
        notifications.save(new Notification(userId, title, text, link));
    }

    @Transactional
    public void notifyAllStudents(String title, String message, String link) {
        users.findByRoleAndActiveTrueOrderByFullNameAsc(Role.STUDENT)
                .forEach(u -> notify(u.getId(), title, message, link));
    }

    @Transactional(readOnly = true)
    public Views.NotificationList list(long userId) {
        List<Views.NotificationView> items = notifications.findTop40ByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
                .map(n -> new Views.NotificationView(n.getId(), n.getTitle(), n.getMessage(), n.getLink(),
                        n.isRead(), n.getCreatedAt()))
                .toList();
        return new Views.NotificationList(notifications.countByUserIdAndReadFalse(userId), items);
    }

    @Transactional
    public void markRead(long userId, long id) {
        Notification n = notifications.findById(id).orElseThrow(() -> new NoSuchElementException("Notification not found"));
        if (!n.getUserId().equals(userId)) throw new SecurityException("This notification belongs to another account");
        n.markRead();
    }

    @Transactional
    public void markAllRead(long userId) {
        notifications.findByUserIdAndReadFalse(userId).forEach(Notification::markRead);
    }
}
