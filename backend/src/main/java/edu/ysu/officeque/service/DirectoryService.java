package edu.ysu.officeque.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import edu.ysu.officeque.domain.Availability;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.HourMode;
import edu.ysu.officeque.domain.OfficeHour;
import edu.ysu.officeque.policy.SlotGenerator;
import edu.ysu.officeque.repository.AppointmentRepository;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.OfficeHourRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Faculty directory, profiles, published office hours and bookable slots (FR-03..FR-07). */
@Service
public class DirectoryService {
    private final FacultyProfileRepository faculty;
    private final OfficeHourRepository hours;
    private final AppointmentRepository appointments;
    private final QueueService queue;
    private final NotificationService notifications;
    private final Clock clock;
    private final SlotGenerator slots = new SlotGenerator();

    public DirectoryService(FacultyProfileRepository faculty, OfficeHourRepository hours,
                            AppointmentRepository appointments, QueueService queue,
                            NotificationService notifications, Clock clock) {
        this.faculty = faculty;
        this.hours = hours;
        this.appointments = appointments;
        this.queue = queue;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Views.FacultyCard> search(String search, String availability) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return faculty.findAllByOrderByNameAsc().stream()
                .filter(f -> q.isEmpty() || contains(f.getName(), q) || contains(f.getDepartment(), q)
                        || contains(f.getOffice(), q) || contains(f.getCourses(), q) || contains(f.getEmail(), q))
                .filter(f -> availability == null || availability.isBlank()
                        || f.getAvailability().name().equalsIgnoreCase(availability))
                .map(this::card)
                .sorted(Comparator.comparing((Views.FacultyCard c) -> !c.queue().active())
                        .thenComparing(c -> c.availability().equals("AVAILABLE") ? 0 : c.availability().equals("BUSY") ? 1 : 2)
                        .thenComparing(c -> lastName(c.name())))
                .toList();
    }

    private static String lastName(String name) {
        String[] parts = name.trim().split("\\s+");
        return parts[parts.length - 1];
    }

    private static boolean contains(String field, String q) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(q);
    }

    public FacultyProfile profile(long id) {
        return faculty.findById(id).orElseThrow(() -> new NoSuchElementException("Faculty member not found"));
    }

    Views.FacultyCard card(FacultyProfile f) {
        List<OfficeHour> list = hours.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(f.getId());
        DayOfWeek today = LocalDate.now(clock).getDayOfWeek();
        boolean hoursToday = list.stream().anyMatch(h -> h.getDayOfWeek() == today && h.getMode() != HourMode.BY_APPOINTMENT);
        return new Views.FacultyCard(f.getId(), f.getUserId() == null ? 0 : f.getUserId(), f.getName(), f.getTitle(),
                f.getDepartment(), f.getEmail(), f.getPhone(), f.getOffice(), f.getAvailability().name(),
                f.getStatusMessage(), f.getAvatarColor(), hoursToday, nextHours(list), queue.summary(f.getId()));
    }

    /** Human-readable next upcoming walk-in block, for directory cards. */
    String nextHours(List<OfficeHour> list) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (int offset = 0; offset < 7; offset++) {
            LocalDate date = now.toLocalDate().plusDays(offset);
            for (OfficeHour h : list) {
                if (h.getDayOfWeek() != date.getDayOfWeek() || h.getMode() == HourMode.BY_APPOINTMENT) continue;
                if (offset == 0 && !date.atTime(h.getEndTime()).isAfter(now)) continue;
                String day = offset == 0 ? "Today" : offset == 1 ? "Tomorrow"
                        : date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.US);
                return day + " " + fmt(h.getStartTime()) + "–" + fmt(h.getEndTime())
                        + (h.getMode() == HourMode.VIRTUAL ? " (virtual)" : "");
            }
        }
        return null;
    }

    static String fmt(LocalTime t) {
        int h = t.getHour() % 12 == 0 ? 12 : t.getHour() % 12;
        String m = t.getMinute() == 0 ? "" : String.format(":%02d", t.getMinute());
        return h + m + (t.getHour() < 12 ? " AM" : " PM");
    }

    @Transactional(readOnly = true)
    public Views.FacultyDetail detail(long id) {
        FacultyProfile f = profile(id);
        List<String> courses = f.getCourses() == null ? List.of()
                : Arrays.stream(f.getCourses().split("\\R")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new Views.FacultyDetail(card(f), f.getOfficeHoursNote(), courses, hourViews(id), f.getVisitMinutes());
    }

    @Transactional(readOnly = true)
    public List<Views.Hour> hourViews(long facultyId) {
        return hours.findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(facultyId).stream().map(DirectoryService::view).toList();
    }

    static Views.Hour view(OfficeHour h) {
        return new Views.Hour(h.getId(), h.getFacultyId(), h.getDayOfWeek(), h.getStartTime(), h.getEndTime(),
                h.getMode().name(), h.getLocation(), h.getNote());
    }

    public record HourInput(DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, HourMode mode,
                            String location, String note) { }

    private void validate(HourInput in) {
        if (in.dayOfWeek() == null) throw new IllegalArgumentException("Choose a day of the week");
        if (in.startTime() == null || in.endTime() == null) throw new IllegalArgumentException("Enter a start and end time");
        if (!in.endTime().isAfter(in.startTime())) throw new IllegalArgumentException("End time must be after the start time");
        if (in.startTime().isBefore(LocalTime.of(7, 0)) || in.endTime().isAfter(LocalTime.of(22, 0))) {
            throw new IllegalArgumentException("Office hours must fall between 7:00 AM and 10:00 PM");
        }
    }

    private void checkOverlap(long facultyId, HourInput in, Long ignoreId) {
        boolean overlap = hours.findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(facultyId, in.dayOfWeek()).stream()
                .filter(h -> ignoreId == null || !h.getId().equals(ignoreId))
                .anyMatch(h -> in.startTime().isBefore(h.getEndTime()) && h.getStartTime().isBefore(in.endTime()));
        if (overlap) throw new BusinessConflictException("These hours overlap another block you posted on that day");
    }

    @Transactional
    public Views.Hour addHour(long facultyId, HourInput in) {
        validate(in);
        checkOverlap(facultyId, in, null);
        FacultyProfile f = profile(facultyId);
        OfficeHour saved = hours.save(new OfficeHour(facultyId, in.dayOfWeek(), in.startTime(), in.endTime(),
                in.mode() == null ? HourMode.IN_PERSON : in.mode(),
                Text.optional(in.location(), 160) == null ? f.getOffice() : in.location().trim(), Text.optional(in.note(), 200)));
        announceHoursChange(f, "added " + label(saved));
        return view(saved);
    }

    @Transactional
    public Views.Hour updateHour(long facultyId, long hourId, HourInput in) {
        OfficeHour h = owned(facultyId, hourId);
        validate(in);
        checkOverlap(facultyId, in, hourId);
        h.update(in.dayOfWeek(), in.startTime(), in.endTime(), in.mode() == null ? HourMode.IN_PERSON : in.mode(),
                Text.optional(in.location(), 160), Text.optional(in.note(), 200));
        announceHoursChange(profile(facultyId), "updated " + label(h));
        return view(h);
    }

    @Transactional
    public void deleteHour(long facultyId, long hourId) {
        OfficeHour h = owned(facultyId, hourId);
        hours.delete(h);
        announceHoursChange(profile(facultyId), "removed " + label(h));
    }

    private OfficeHour owned(long facultyId, long hourId) {
        OfficeHour h = hours.findById(hourId).orElseThrow(() -> new NoSuchElementException("Office hour not found"));
        if (!h.getFacultyId().equals(facultyId)) throw new SecurityException("Cannot edit another faculty member's schedule");
        return h;
    }

    private static String label(OfficeHour h) {
        return h.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.US) + " " + fmt(h.getStartTime()) + "–" + fmt(h.getEndTime());
    }

    private void announceHoursChange(FacultyProfile f, String what) {
        notifications.notifyAllStudents("Office hours changed", f.getName() + " " + what + ".", "faculty/" + f.getId());
    }

    public record ProfileInput(String title, String office, String phone, String officeHoursNote, String courses,
                               Integer visitMinutes) { }

    @Transactional
    public Views.FacultyDetail updateProfile(long facultyId, ProfileInput in) {
        FacultyProfile f = profile(facultyId);
        f.setTitle(Text.optional(in.title(), 120));
        f.setOffice(Text.required(in.office(), 160, "Office location"));
        f.setPhone(Text.optional(in.phone(), 40));
        f.setOfficeHoursNote(Text.optional(in.officeHoursNote(), 600));
        f.setCourses(Text.optional(in.courses(), 3000));
        if (in.visitMinutes() != null) {
            if (in.visitMinutes() < 2 || in.visitMinutes() > 60) {
                throw new IllegalArgumentException("Average visit length must be between 2 and 60 minutes");
            }
            f.setVisitMinutes(in.visitMinutes());
        }
        return detail(facultyId);
    }

    @Transactional
    public Views.FacultyCard setAvailability(long facultyId, Availability availability, String message) {
        if (availability == null) throw new IllegalArgumentException("Choose Available, Busy or Away");
        FacultyProfile f = profile(facultyId);
        f.setAvailability(availability);
        f.setStatusMessage(Text.optional(message, 200));
        return card(f);
    }

    @Transactional(readOnly = true)
    public List<Views.Slot> slots(long facultyId, LocalDate date, int minutes) {
        profile(facultyId);
        if (date == null) throw new IllegalArgumentException("Choose a date");
        if (date.isBefore(LocalDate.now(clock))) throw new IllegalArgumentException("Choose today or a future date");
        if (date.isAfter(LocalDate.now(clock).plusDays(90))) throw new IllegalArgumentException("Appointments can be booked up to 90 days ahead");
        var blocks = hours.findByFacultyIdAndDayOfWeekOrderByStartTimeAsc(facultyId, date.getDayOfWeek()).stream()
                .map(h -> new SlotGenerator.Block(h.getStartTime(), h.getEndTime(), h.getMode().name(), h.getLocation()))
                .toList();
        var busy = appointments.findByFacultyIdAndStatusInAndStartTimeBetween(facultyId, AppointmentService.HOLDS_SLOT,
                        date.atStartOfDay().minusHours(2), date.plusDays(1).atStartOfDay()).stream()
                .map(a -> new SlotGenerator.Busy(a.getStartTime(), a.getEndTime())).toList();
        return slots.generate(date, blocks, busy, minutes, LocalDateTime.now(clock)).stream()
                .map(s -> new Views.Slot(s.start(), s.end(), s.available(), s.mode(), s.location())).toList();
    }
}
