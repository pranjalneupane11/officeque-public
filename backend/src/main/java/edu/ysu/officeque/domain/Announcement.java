package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A notice published by a faculty member to all students (new in the final release). */
@Entity
public class Announcement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long facultyId;
    @Column(nullable = false, length = 140)
    private String title;
    @Column(length = 6000)
    private String body;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AnnouncementCategory category;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AnnouncementPriority priority;
    @Column(length = 40)
    private String course;
    private boolean pinned;
    private Long attachmentId;
    private Instant createdAt;
    private Instant updatedAt;

    protected Announcement() { }

    public Announcement(Long facultyId, String title, String body, AnnouncementCategory category,
                        AnnouncementPriority priority, String course, boolean pinned) {
        this.facultyId = facultyId;
        this.createdAt = Instant.now();
        update(title, body, category, priority, course, pinned);
        this.updatedAt = null;
    }

    public final void update(String title, String body, AnnouncementCategory category,
                             AnnouncementPriority priority, String course, boolean pinned) {
        this.title = title;
        this.body = body;
        this.category = category;
        this.priority = priority;
        this.course = course;
        this.pinned = pinned;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getFacultyId() { return facultyId; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public AnnouncementCategory getCategory() { return category; }
    public AnnouncementPriority getPriority() { return priority; }
    public String getCourse() { return course; }
    public boolean isPinned() { return pinned; }
    public Long getAttachmentId() { return attachmentId; }
    public void setAttachmentId(Long attachmentId) { this.attachmentId = attachmentId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
