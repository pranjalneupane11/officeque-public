package edu.ysu.officeque.service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** JSON views returned by the REST API. Entities are never serialized directly. */
public final class Views {
    private Views() { }

    public record Me(long id, String email, String fullName, String role, Long facultyId, String program,
                     String initials) { }

    public record Hour(long id, long facultyId, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
                       String mode, String location, String note) { }

    public record QueueSummary(boolean active, long sessionId, long waiting, long inMeeting,
                               int estimatedWaitMinutes, int visitMinutes) { }

    public record FacultyCard(long id, long userId, String name, String title, String department, String email,
                              String phone, String office, String availability, String statusMessage,
                              String avatarColor, boolean hoursToday, String nextHours, QueueSummary queue) { }

    public record FacultyDetail(FacultyCard card, String officeHoursNote, List<String> courses, List<Hour> hours,
                                int visitMinutes) { }

    public record QueueReceipt(long entryId, String status, int position, int estimatedWaitMinutes) { }

    public record MyQueueEntry(long id, long facultyId, String facultyName, String office, String reason,
                               String status, int position, int estimatedWaitMinutes, Instant joinedAt) { }

    public record ConsoleEntry(long id, long studentId, String studentName, String studentEmail, String reason,
                               String status, Integer position, Instant joinedAt, Instant startedAt) { }

    public record QueueConsole(QueueSummary summary, String availability, String statusMessage,
                               List<ConsoleEntry> entries, long servedToday) { }

    public record Slot(LocalDateTime start, LocalDateTime end, boolean available, String mode, String location) { }

    public record AppointmentReceipt(long appointmentId, String status, String message) { }

    public record AppointmentView(long id, long studentId, String studentName, String studentEmail, long facultyId,
                                  String facultyName, String office, LocalDateTime startTime, LocalDateTime endTime,
                                  String status, String topic, String mode, String facultyNote, Instant createdAt) { }

    public record FileView(long id, String name, String title, String course, String contentType, long sizeBytes,
                           String scope, Long facultyId, String facultyName, Instant uploadedAt) { }

    public record AnnouncementView(long id, long facultyId, String facultyName, String avatarColor, String title,
                                   String body, String category, String priority, String course, boolean pinned,
                                   FileView attachment, Instant createdAt, Instant updatedAt) { }

    public record Contact(long userId, String name, String email, String role, String subtitle, String avatarColor) { }

    public record Conversation(Contact peer, String lastMessage, Instant lastAt, long unread, boolean lastFromMe) { }

    public record MessageView(long id, long senderId, long recipientId, String content, Instant sentAt,
                              Instant readAt, boolean mine, FileView attachment) { }

    public record NotificationView(long id, String title, String message, String link, boolean read,
                                   Instant createdAt) { }

    public record NotificationList(long unread, List<NotificationView> items) { }

    public record HistoryView(long id, String source, long studentId, String studentName, long facultyId,
                              String facultyName, String reason, Instant startedAt, Instant endedAt) { }

    public record AccountView(long id, String email, String fullName, String role, boolean active, String program,
                              Instant createdAt, Instant lastLoginAt) { }

    public record TempPassword(long userId, String email, String temporaryPassword) { }

    public static String initials(String name) {
        String clean = name.replaceFirst("^(Dr\\.|Prof\\.)\\s*", "").trim();
        StringBuilder sb = new StringBuilder();
        for (String part : clean.split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(part.charAt(0)));
        }
        return sb.toString();
    }
}
