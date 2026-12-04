package edu.ysu.officeque.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class FacultyProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 120)
    private String title;
    @Column(length = 120)
    private String department;
    @Column(length = 160)
    private String email;
    @Column(length = 40)
    private String phone;
    @Column(length = 160)
    private String office;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Availability availability = Availability.AWAY;
    @Column(length = 200)
    private String statusMessage;
    @Column(length = 600)
    private String officeHoursNote;
    @Column(length = 3000)
    private String courses;
    @Column(length = 12)
    private String avatarColor;
    private int visitMinutes = 10;

    protected FacultyProfile() { }

    public FacultyProfile(String name, String title, String department, String email, String phone,
                          String office, String avatarColor) {
        this.name = name;
        this.title = title;
        this.department = department;
        this.email = email;
        this.phone = phone;
        this.office = office;
        this.avatarColor = avatarColor;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getName() { return name; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDepartment() { return department; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getOffice() { return office; }
    public void setOffice(String office) { this.office = office; }
    public Availability getAvailability() { return availability; }
    public void setAvailability(Availability availability) { this.availability = availability; }
    public String getStatusMessage() { return statusMessage; }
    public void setStatusMessage(String statusMessage) { this.statusMessage = statusMessage; }
    public String getOfficeHoursNote() { return officeHoursNote; }
    public void setOfficeHoursNote(String officeHoursNote) { this.officeHoursNote = officeHoursNote; }
    public String getCourses() { return courses; }
    public void setCourses(String courses) { this.courses = courses; }
    public String getAvatarColor() { return avatarColor; }
    public int getVisitMinutes() { return visitMinutes; }
    public void setVisitMinutes(int visitMinutes) { this.visitMinutes = visitMinutes; }
}
