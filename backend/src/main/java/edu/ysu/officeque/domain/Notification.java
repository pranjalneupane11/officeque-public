package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** In-app notification shown in the bell menu (UR-06 confirmations that outlive the page). */
@Entity
@Table(name = "app_notification")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Column(length = 160)
    private String title;
    @Column(length = 400)
    private String message;
    @Column(length = 60)
    private String link;
    @Column(name = "is_read")
    private boolean read;
    private Instant createdAt;

    protected Notification() { }

    public Notification(Long userId, String title, String message, String link) {
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.link = link;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getLink() { return link; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
    public void markRead() { this.read = true; }
}
