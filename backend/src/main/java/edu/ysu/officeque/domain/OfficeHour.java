package edu.ysu.officeque.domain;

import java.time.DayOfWeek;
import java.time.LocalTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A recurring weekly office-hour block published by a faculty member (FR-05, FR-06). */
@Entity
public class OfficeHour {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long facultyId;
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    @Enumerated(EnumType.STRING)
    @Column(name = "hour_mode", length = 20)
    private HourMode mode;
    @Column(length = 160)
    private String location;
    @Column(length = 200)
    private String note;

    protected OfficeHour() { }

    public OfficeHour(Long facultyId, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                      HourMode mode, String location, String note) {
        this.facultyId = facultyId;
        update(dayOfWeek, startTime, endTime, mode, location, note);
    }

    public final void update(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                             HourMode mode, String location, String note) {
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.mode = mode;
        this.location = location;
        this.note = note;
    }

    public Long getId() { return id; }
    public Long getFacultyId() { return facultyId; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public HourMode getMode() { return mode; }
    public String getLocation() { return location; }
    public String getNote() { return note; }
}
