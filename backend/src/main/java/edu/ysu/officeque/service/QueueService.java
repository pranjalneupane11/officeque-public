package edu.ysu.officeque.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.ActorRole;
import edu.ysu.officeque.domain.Availability;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.MeetingRecord;
import edu.ysu.officeque.domain.OfficeHourSession;
import edu.ysu.officeque.domain.QueueEntry;
import edu.ysu.officeque.domain.QueueStatus;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.QueuePositionCalculator;
import edu.ysu.officeque.policy.QueueTransitionPolicy;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.MeetingRecordRepository;
import edu.ysu.officeque.repository.OfficeHourSessionRepository;
import edu.ysu.officeque.repository.QueueEntryRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Live office-hour queue (FR-08..FR-14). Rules come from QueueTransitionPolicy and QueuePositionCalculator. */
@Service
public class QueueService {
    static final EnumSet<QueueStatus> ACTIVE = EnumSet.of(QueueStatus.WAITING, QueueStatus.IN_MEETING);

    private final OfficeHourSessionRepository sessions;
    private final QueueEntryRepository entries;
    private final FacultyProfileRepository faculty;
    private final UserAccountRepository users;
    private final MeetingRecordRepository history;
    private final NotificationService notifications;
    private final Clock clock;
    private final QueuePositionCalculator calculator = new QueuePositionCalculator();
    private final QueueTransitionPolicy transitions = new QueueTransitionPolicy();

    public QueueService(OfficeHourSessionRepository sessions, QueueEntryRepository entries,
                        FacultyProfileRepository faculty, UserAccountRepository users,
                        MeetingRecordRepository history, NotificationService notifications, Clock clock) {
        this.sessions = sessions;
        this.entries = entries;
        this.faculty = faculty;
        this.users = users;
        this.history = history;
        this.notifications = notifications;
        this.clock = clock;
    }

    private FacultyProfile profile(long facultyId) {
        return faculty.findById(facultyId).orElseThrow(() -> new NoSuchElementException("Faculty member not found"));
    }

    @Transactional(readOnly = true)
    public Views.QueueSummary summary(long facultyId) {
        int visit = faculty.findById(facultyId).map(FacultyProfile::getVisitMinutes).orElse(10);
        return sessions.findFirstByFacultyIdAndActiveTrueOrderByIdDesc(facultyId)
                .map(s -> {
                    long waiting = entries.countBySessionIdAndStatus(s.getId(), QueueStatus.WAITING);
                    long meeting = entries.countBySessionIdAndStatus(s.getId(), QueueStatus.IN_MEETING);
                    return new Views.QueueSummary(true, s.getId(), waiting, meeting, (int) waiting * visit, visit);
                })
                .orElse(new Views.QueueSummary(false, 0, 0, 0, 0, visit));
    }

    @Transactional
    public Views.QueueReceipt join(long studentId, long facultyId, Long sessionId, String reason) {
        if (facultyId <= 0) throw new IllegalArgumentException("Choose a faculty member");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Add a short reason for your visit");
        if (reason.trim().length() > 500) throw new IllegalArgumentException("Keep the reason under 500 characters");
        // Serialize joins for this professor so a double-click or two tabs cannot create two active entries.
        FacultyProfile prof = faculty.lockById(facultyId)
                .orElseThrow(() -> new NoSuchElementException("Faculty member not found"));
        OfficeHourSession session = sessionId == null
                ? sessions.findFirstByFacultyIdAndActiveTrueOrderByIdDesc(facultyId).orElseThrow(() ->
                        new BusinessConflictException(prof.getName() + "'s queue is not open right now. Try booking an appointment instead."))
                : sessions.findById(sessionId).orElseThrow(() -> new NoSuchElementException("Office-hour session not found"));
        if (!session.isActive() || !session.getFacultyId().equals(facultyId)) {
            throw new BusinessConflictException("Faculty office hours are not active for this session");
        }
        if (entries.existsBySessionIdAndStudentIdAndStatusIn(session.getId(), studentId, ACTIVE)) {
            throw new BusinessConflictException("Student already has an active queue entry");
        }
        QueueEntry saved = entries.saveAndFlush(new QueueEntry(session.getId(), studentId, facultyId, reason.trim()));
        QueuePositionCalculator.Position position = position(saved, prof.getVisitMinutes());
        String student = users.findById(studentId).map(UserAccount::getFullName).orElse("A student");
        notifications.notify(prof.getUserId(), "Student joined your queue",
                student + " is #" + position.position() + ": " + saved.getReason(), "queue");
        return new Views.QueueReceipt(saved.getId(), saved.getStatus().name(), position.position(),
                position.estimatedWaitMinutes());
    }

    private QueuePositionCalculator.Position position(QueueEntry entry, int visitMinutes) {
        var snapshots = entries.findBySessionIdOrderByIdAsc(entry.getSessionId()).stream()
                .map(e -> new QueuePositionCalculator.Snapshot(e.getId(), e.getStatus())).toList();
        return calculator.calculate(snapshots, entry.getId(), visitMinutes);
    }

    @Transactional(readOnly = true)
    public List<Views.MyQueueEntry> mine(long studentId) {
        List<Views.MyQueueEntry> list = new ArrayList<>();
        for (QueueEntry e : entries.findByStudentIdAndStatusInOrderByIdDesc(studentId, ACTIVE)) {
            FacultyProfile prof = profile(e.getFacultyId());
            int pos = 0, wait = 0;
            if (e.getStatus() == QueueStatus.WAITING) {
                var p = position(e, prof.getVisitMinutes());
                pos = p.position();
                wait = p.estimatedWaitMinutes();
            }
            list.add(new Views.MyQueueEntry(e.getId(), prof.getId(), prof.getName(), prof.getOffice(), e.getReason(),
                    e.getStatus().name(), pos, wait, e.getJoinedAt()));
        }
        return list;
    }

    @Transactional
    public void changeStatus(long entryId, QueueStatus target, ActorRole role, long ownerId) {
        QueueEntry entry = entries.findById(entryId)
                .orElseThrow(() -> new NoSuchElementException("Queue entry not found"));
        long allowedOwner = role == ActorRole.FACULTY ? entry.getFacultyId() : entry.getStudentId();
        if (allowedOwner != ownerId) {
            throw new SecurityException("Cannot modify another user's queue entry");
        }
        entry.setStatus(transitions.change(entry.getStatus(), target, role));
        entries.save(entry);
        FacultyProfile prof = profile(entry.getFacultyId());
        switch (target) {
            case IN_MEETING -> notifications.notify(entry.getStudentId(), "It's your turn",
                    prof.getName() + " is ready to see you" + (prof.getOffice() == null ? "" : " in " + prof.getOffice()) + ".", "queue");
            case COMPLETED -> {
                history.save(new MeetingRecord(entry.getStudentId(), entry.getFacultyId(), "QUEUE", entry.getId(),
                        entry.getReason(), entry.getStartedAt(), entry.getEndedAt()));
                notifications.notify(entry.getStudentId(), "Visit completed",
                        "Your visit with " + prof.getName() + " was saved to your visit history.", "history");
            }
            case ABSENT -> notifications.notify(entry.getStudentId(), "Marked absent",
                    prof.getName() + " called you but you were not present. You can rejoin while the queue is open.", "queue");
            case LEFT -> notifications.notify(prof.getUserId(), "Student left your queue",
                    users.findById(entry.getStudentId()).map(UserAccount::getFullName).orElse("A student") + " left the queue.", "queue");
            default -> { }
        }
    }

    @Transactional
    public Views.QueueSummary openSession(long facultyId, String location) {
        FacultyProfile prof = profile(facultyId);
        if (sessions.findFirstByFacultyIdAndActiveTrueOrderByIdDesc(facultyId).isEmpty()) {
            OfficeHourSession s = new OfficeHourSession(facultyId, true);
            s.setLocation(location == null || location.isBlank() ? prof.getOffice() : location.trim());
            sessions.save(s);
        }
        prof.setAvailability(Availability.AVAILABLE);
        return summary(facultyId);
    }

    /** Closing a session releases everyone still waiting (WAITING -> LEFT) and notifies them. */
    @Transactional
    public Views.QueueSummary closeSession(long facultyId) {
        FacultyProfile prof = profile(facultyId);
        for (OfficeHourSession s : sessions.findByFacultyIdOrderByIdDesc(facultyId)) {
            if (!s.isActive()) continue;
            for (QueueEntry e : entries.findBySessionIdAndStatusOrderByIdAsc(s.getId(), QueueStatus.WAITING)) {
                e.setStatus(QueueStatus.LEFT);
                notifications.notify(e.getStudentId(), "Queue closed",
                        prof.getName() + " closed office hours before your turn. Please book an appointment or send a message.", "appointments");
            }
            s.close();
        }
        prof.setAvailability(Availability.AWAY);
        return summary(facultyId);
    }

    @Transactional(readOnly = true)
    public Views.QueueConsole console(long facultyId) {
        FacultyProfile prof = profile(facultyId);
        Views.QueueSummary summary = summary(facultyId);
        List<Views.ConsoleEntry> list = new ArrayList<>();
        if (summary.active()) {
            List<QueueEntry> all = entries.findBySessionIdOrderByIdAsc(summary.sessionId());
            Map<Long, UserAccount> people = users.findAllById(all.stream().map(QueueEntry::getStudentId).toList())
                    .stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));
            int pos = 0;
            for (QueueEntry e : all) {
                Integer p = null;
                if (e.getStatus() == QueueStatus.WAITING) p = ++pos;
                UserAccount s = people.get(e.getStudentId());
                list.add(new Views.ConsoleEntry(e.getId(), e.getStudentId(), s == null ? "Student" : s.getFullName(),
                        s == null ? "" : s.getEmail(), e.getReason(), e.getStatus().name(), p, e.getJoinedAt(),
                        e.getStartedAt()));
            }
        }
        ZoneId zone = clock.getZone();
        Instant startOfDay = LocalDate.now(clock).atStartOfDay(zone).toInstant();
        long served = history.findByFacultyIdOrderByEndedAtDesc(facultyId).stream()
                .filter(r -> r.getEndedAt() != null && r.getEndedAt().isAfter(startOfDay)).count();
        return new Views.QueueConsole(summary, prof.getAvailability().name(), prof.getStatusMessage(), list, served);
    }
}
