package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** One student's place in a live office-hour queue. Position is derived, never stored. */
@Entity
public class QueueEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long sessionId;
    private Long studentId;
    private Long facultyId;
    @Column(length = 500)
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private QueueStatus status;
    private Instant joinedAt;
    private Instant startedAt;
    private Instant endedAt;

    protected QueueEntry() { }

    public QueueEntry(Long sessionId, Long studentId, Long facultyId, String reason) {
        this.sessionId = sessionId;
        this.studentId = studentId;
        this.facultyId = facultyId;
        this.reason = reason;
        this.status = QueueStatus.WAITING;
        this.joinedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public Long getStudentId() { return studentId; }
    public Long getFacultyId() { return facultyId; }
    public String getReason() { return reason; }
    public QueueStatus getStatus() { return status; }
    public Instant getJoinedAt() { return joinedAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }

    public void setStatus(QueueStatus status) {
        this.status = status;
        if (status == QueueStatus.IN_MEETING) startedAt = Instant.now();
        if (status == QueueStatus.COMPLETED || status == QueueStatus.ABSENT || status == QueueStatus.LEFT) {
            endedAt = Instant.now();
        }
    }
}
