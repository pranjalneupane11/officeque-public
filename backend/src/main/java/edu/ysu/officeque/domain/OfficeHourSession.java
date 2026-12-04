package edu.ysu.officeque.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A live queue opened by a faculty member for one sitting of office hours. */
@Entity
public class OfficeHourSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long facultyId;
    private boolean active;
    @Column(length = 160)
    private String location;
    private Instant openedAt;
    private Instant closedAt;

    protected OfficeHourSession() { }

    public OfficeHourSession(Long facultyId, boolean active) {
        this.facultyId = facultyId;
        this.active = active;
        this.openedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getFacultyId() { return facultyId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Instant getOpenedAt() { return openedAt; }
    public Instant getClosedAt() { return closedAt; }
    public void close() { this.active = false; this.closedAt = Instant.now(); }
}
