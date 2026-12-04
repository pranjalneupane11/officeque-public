package edu.ysu.officeque.domain;

import java.time.Instant;
import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long facultyId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private AppointmentStatus status;
    @Column(length = 300)
    private String topic;
    @Enumerated(EnumType.STRING)
    @Column(name = "meeting_mode", length = 20)
    private HourMode mode;
    @Column(length = 500)
    private String facultyNote;
    private Instant createdAt;

    protected Appointment() { }

    public Appointment(Long studentId, Long facultyId, LocalDateTime startTime, LocalDateTime endTime) {
        this(studentId, facultyId, startTime, endTime, "Office-hour appointment", HourMode.IN_PERSON);
    }

    public Appointment(Long studentId, Long facultyId, LocalDateTime startTime, LocalDateTime endTime,
                       String topic, HourMode mode) {
        this.studentId = studentId;
        this.facultyId = facultyId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.topic = topic;
        this.mode = mode;
        this.status = AppointmentStatus.PENDING;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public Long getFacultyId() { return facultyId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }
    public String getTopic() { return topic; }
    public HourMode getMode() { return mode; }
    public String getFacultyNote() { return facultyNote; }
    public void setFacultyNote(String facultyNote) { this.facultyNote = facultyNote; }
    public Instant getCreatedAt() { return createdAt; }
}
