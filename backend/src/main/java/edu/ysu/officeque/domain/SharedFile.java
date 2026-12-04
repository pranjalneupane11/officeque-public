package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class SharedFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long ownerId;
    private Long recipientId;
    private Long facultyId;
    @Enumerated(EnumType.STRING)
    @Column(name = "file_scope", length = 20)
    private FileScope scope;
    @Column(length = 160)
    private String title;
    @Column(length = 40)
    private String course;
    @Column(length = 200)
    private String originalName;
    @Column(length = 80)
    private String storedName;
    @Column(length = 120)
    private String contentType;
    private long sizeBytes;
    private Instant uploadedAt;

    protected SharedFile() { }

    public SharedFile(Long ownerId, Long recipientId, Long facultyId, FileScope scope, String title,
                      String course, String originalName, String storedName, String contentType, long sizeBytes) {
        this.ownerId = ownerId;
        this.recipientId = recipientId;
        this.facultyId = facultyId;
        this.scope = scope;
        this.title = title;
        this.course = course;
        this.originalName = originalName;
        this.storedName = storedName;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.uploadedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public Long getRecipientId() { return recipientId; }
    public Long getFacultyId() { return facultyId; }
    public FileScope getScope() { return scope; }
    public String getTitle() { return title; }
    public String getCourse() { return course; }
    public String getOriginalName() { return originalName; }
    public String getStoredName() { return storedName; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
