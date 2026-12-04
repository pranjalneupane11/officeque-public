package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** Stored record of a completed visit or appointment (FR-22). */
@Entity
public class MeetingRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long facultyId;
    @Column(length = 20)
    private String source;
    private Long sourceId;
    @Column(length = 500)
    private String reason;
    private Instant startedAt;
    private Instant endedAt;

    protected MeetingRecord() { }

    public MeetingRecord(Long studentId, Long facultyId, String source, Long sourceId, String reason,
                         Instant startedAt, Instant endedAt) {
        this.studentId = studentId;
        this.facultyId = facultyId;
        this.source = source;
        this.sourceId = sourceId;
        this.reason = reason;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public Long getFacultyId() { return facultyId; }
    public String getSource() { return source; }
    public Long getSourceId() { return sourceId; }
    public String getReason() { return reason; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
}
