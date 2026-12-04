package edu.ysu.officeque.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.ActorRole;
import edu.ysu.officeque.domain.Appointment;
import edu.ysu.officeque.domain.AppointmentStatus;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.HourMode;
import edu.ysu.officeque.domain.MeetingRecord;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.AppointmentConflictPolicy;
import edu.ysu.officeque.policy.AppointmentTimeValidator;
import edu.ysu.officeque.policy.AppointmentTransitionPolicy;
import edu.ysu.officeque.repository.AppointmentRepository;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.MeetingRecordRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Appointment scheduling with server-side conflict prevention (FR-15..FR-18). */
@Service
public class AppointmentService {
    static final EnumSet<AppointmentStatus> HOLDS_SLOT = EnumSet.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE MMM d 'at' h:mm a", Locale.US);

    private final AppointmentRepository appointments;
    private final FacultyProfileRepository faculty;
    private final UserAccountRepository users;
    private final MeetingRecordRepository history;
    private final NotificationService notifications;
    private final Clock clock;
    private final AppointmentTimeValidator times = new AppointmentTimeValidator();
    private final AppointmentConflictPolicy conflicts = new AppointmentConflictPolicy();
    private final AppointmentTransitionPolicy transitions = new AppointmentTransitionPolicy();

    public AppointmentService(AppointmentRepository appointments, FacultyProfileRepository faculty,
                              UserAccountRepository users, MeetingRecordRepository history,
                              NotificationService notifications, Clock clock) {
        this.appointments = appointments;
        this.faculty = faculty;
        this.users = users;
        this.history = history;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public Views.AppointmentReceipt request(long studentId, long facultyId, LocalDateTime start, LocalDateTime end,
                                            String topic, HourMode mode) {
        if (facultyId <= 0) throw new IllegalArgumentException("Faculty ID must be positive");
        times.validate(start, end, clock);
        // Serialize bookings for this professor so concurrent requests cannot double-book a slot.
        FacultyProfile prof = faculty.lockById(facultyId)
                .orElseThrow(() -> new NoSuchElementException("Faculty member not found"));
        if (java.time.Duration.between(start, end).toMinutes() < 10) {
            throw new IllegalArgumentException("Appointments must be at least 10 minutes long");
        }
        String subject = Text.optional(topic, 300);
        boolean facultyBusy = appointments.findByFacultyIdAndStatusIn(facultyId, HOLDS_SLOT).stream()
                .anyMatch(a -> conflicts.overlaps(start, end, a.getStartTime(), a.getEndTime()));
        if (facultyBusy) {
            throw new BusinessConflictException("This appointment time is no longer available. Please select another time.");
        }
        boolean studentBusy = appointments.findByStudentIdAndStatusIn(studentId, HOLDS_SLOT).stream()
                .anyMatch(a -> conflicts.overlaps(start, end, a.getStartTime(), a.getEndTime()));
        if (studentBusy) {
            throw new BusinessConflictException("You already have an appointment at this time.");
        }
        Appointment saved = appointments.save(new Appointment(studentId, facultyId, start, end,
                subject == null ? "Office-hour appointment" : subject, mode == null ? HourMode.IN_PERSON : mode));
        String student = users.findById(studentId).map(UserAccount::getFullName).orElse("A student");
        notifications.notify(prof.getUserId(), "New appointment request",
                student + " requested " + WHEN.format(start) + ": " + saved.getTopic(), "appointments");
        return new Views.AppointmentReceipt(saved.getId(), saved.getStatus().name(),
                "Request sent to " + prof.getName() + ". It stays pending until they confirm it.");
    }

    @Transactional(readOnly = true)
    public List<Views.AppointmentView> list(UserAccount user) {
        List<Appointment> rows = user.getRole() == Role.FACULTY
                ? appointments.findByFacultyIdOrderByStartTimeDesc(user.getFacultyProfileId())
                : appointments.findByStudentIdOrderByStartTimeDesc(user.getId());
        return views(rows);
    }

    List<Views.AppointmentView> views(List<Appointment> rows) {
        Map<Long, UserAccount> students = users.findAllById(rows.stream().map(Appointment::getStudentId).distinct().toList())
                .stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        Map<Long, FacultyProfile> profs = faculty.findAllById(rows.stream().map(Appointment::getFacultyId).distinct().toList())
                .stream().collect(Collectors.toMap(FacultyProfile::getId, Function.identity()));
        return rows.stream().map(a -> {
            UserAccount s = students.get(a.getStudentId());
            FacultyProfile f = profs.get(a.getFacultyId());
            return new Views.AppointmentView(a.getId(), a.getStudentId(), s == null ? "Student" : s.getFullName(),
                    s == null ? "" : s.getEmail(), a.getFacultyId(), f == null ? "Faculty" : f.getName(),
                    f == null ? null : f.getOffice(), a.getStartTime(), a.getEndTime(), a.getStatus().name(),
                    a.getTopic(), a.getMode() == null ? "IN_PERSON" : a.getMode().name(), a.getFacultyNote(),
                    a.getCreatedAt());
        }).toList();
    }

    @Transactional
    public Views.AppointmentView changeStatus(UserAccount user, long id, AppointmentStatus next, String note) {
        Appointment a = appointments.findById(id).orElseThrow(() -> new NoSuchElementException("Appointment not found"));
        ActorRole actor;
        if (user.getRole() == Role.FACULTY) {
            if (!a.getFacultyId().equals(user.getFacultyProfileId())) throw new SecurityException("Not your appointment");
            actor = ActorRole.FACULTY;
        } else if (user.getRole() == Role.STUDENT) {
            if (!a.getStudentId().equals(user.getId())) throw new SecurityException("Not your appointment");
            actor = ActorRole.STUDENT;
        } else {
            throw new SecurityException("Only the student or faculty member can change this appointment");
        }
        a.setStatus(transitions.change(a.getStatus(), next, actor));
        String clean = Text.optional(note, 500);
        if (clean != null) a.setFacultyNote(clean);
        FacultyProfile prof = faculty.findById(a.getFacultyId()).orElseThrow();
        String when = WHEN.format(a.getStartTime());
        if (actor == ActorRole.FACULTY) {
            String verb = switch (next) {
                case CONFIRMED -> "confirmed";
                case REJECTED -> "declined";
                case CANCELLED -> "cancelled";
                case COMPLETED -> "marked completed";
                default -> next.name().toLowerCase();
            };
            notifications.notify(a.getStudentId(), "Appointment " + verb,
                    prof.getName() + " " + verb + " your appointment on " + when + (clean == null ? "." : ": " + clean),
                    "appointments");
            if (next == AppointmentStatus.COMPLETED) {
                ZoneId zone = clock.getZone();
                Instant s = a.getStartTime().atZone(zone).toInstant();
                Instant e = a.getEndTime().atZone(zone).toInstant();
                history.save(new MeetingRecord(a.getStudentId(), a.getFacultyId(), "APPOINTMENT", a.getId(),
                        a.getTopic(), s, e));
            }
        } else {
            String student = users.findById(a.getStudentId()).map(UserAccount::getFullName).orElse("A student");
            notifications.notify(prof.getUserId(), "Appointment cancelled",
                    student + " cancelled the appointment on " + when + ".", "appointments");
        }
        return views(List.of(a)).get(0);
    }
}
