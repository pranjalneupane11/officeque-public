package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A private student-faculty chat message, visible only to its two participants (FR-19..21). */
@Entity
public class DirectMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long senderId;
    private Long recipientId;
    @Column(length = 4000)
    private String content;
    private Long attachmentId;
    private Instant sentAt;
    private Instant readAt;

    protected DirectMessage() { }

    public DirectMessage(Long senderId, Long recipientId, String content, Long attachmentId) {
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.content = content;
        this.attachmentId = attachmentId;
        this.sentAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public Long getRecipientId() { return recipientId; }
    public String getContent() { return content; }
    public Long getAttachmentId() { return attachmentId; }
    public Instant getSentAt() { return sentAt; }
    public Instant getReadAt() { return readAt; }
    public void markRead() { if (readAt == null) readAt = Instant.now(); }
}
