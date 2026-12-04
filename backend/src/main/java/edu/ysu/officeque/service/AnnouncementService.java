package edu.ysu.officeque.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.Announcement;
import edu.ysu.officeque.domain.AnnouncementCategory;
import edu.ysu.officeque.domain.AnnouncementPriority;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.FileScope;
import edu.ysu.officeque.domain.SharedFile;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.AnnouncementRepository;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.SharedFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Faculty announcements and notices, visible to every signed-in user (new in the final release). */
@Service
public class AnnouncementService {
    private final AnnouncementRepository announcements;
    private final FacultyProfileRepository faculty;
    private final SharedFileRepository files;
    private final FileStorageService storage;
    private final NotificationService notifications;

    public AnnouncementService(AnnouncementRepository announcements, FacultyProfileRepository faculty,
                               SharedFileRepository files, FileStorageService storage,
                               NotificationService notifications) {
        this.announcements = announcements;
        this.faculty = faculty;
        this.files = files;
        this.storage = storage;
        this.notifications = notifications;
    }

    public record Input(String title, String body, AnnouncementCategory category, AnnouncementPriority priority,
                        String course, boolean pinned) { }

    @Transactional(readOnly = true)
    public List<Views.AnnouncementView> list(Long facultyId, String category, String search) {
        List<Announcement> rows = facultyId == null ? announcements.findAllByOrderByPinnedDescCreatedAtDesc()
                : announcements.findByFacultyIdOrderByPinnedDescCreatedAtDesc(facultyId);
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        rows = rows.stream()
                .filter(a -> category == null || category.isBlank() || a.getCategory().name().equalsIgnoreCase(category))
                .filter(a -> q.isEmpty() || a.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || (a.getBody() != null && a.getBody().toLowerCase(Locale.ROOT).contains(q))
                        || (a.getCourse() != null && a.getCourse().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        return views(rows);
    }

    private List<Views.AnnouncementView> views(List<Announcement> rows) {
        Map<Long, FacultyProfile> profs = faculty.findAllById(rows.stream().map(Announcement::getFacultyId).distinct().toList())
                .stream().collect(Collectors.toMap(FacultyProfile::getId, Function.identity()));
        Map<Long, SharedFile> attachments = files.findAllById(rows.stream().map(Announcement::getAttachmentId)
                        .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(SharedFile::getId, Function.identity()));
        return rows.stream().map(a -> {
            FacultyProfile f = profs.get(a.getFacultyId());
            SharedFile file = a.getAttachmentId() == null ? null : attachments.get(a.getAttachmentId());
            return new Views.AnnouncementView(a.getId(), a.getFacultyId(), f == null ? "Faculty" : f.getName(),
                    f == null ? "#555" : f.getAvatarColor(), a.getTitle(), a.getBody(), a.getCategory().name(),
                    a.getPriority().name(), a.getCourse(), a.isPinned(), FileStorageService.view(file, f),
                    a.getCreatedAt(), a.getUpdatedAt());
        }).toList();
    }

    private Input clean(Input in) {
        return new Input(Text.required(in.title(), 140, "Title"), Text.required(in.body(), 6000, "Announcement text"),
                in.category() == null ? AnnouncementCategory.GENERAL : in.category(),
                in.priority() == null ? AnnouncementPriority.NORMAL : in.priority(),
                Text.optional(in.course(), 40), in.pinned());
    }

    @Transactional
    public Views.AnnouncementView publish(UserAccount author, long facultyId, Input raw, MultipartFile file) {
        Input in = clean(raw);
        Announcement a = new Announcement(facultyId, in.title(), in.body(), in.category(), in.priority(), in.course(), in.pinned());
        if (file != null && !file.isEmpty()) {
            SharedFile stored = storage.store(file, author.getId(), null, facultyId, FileScope.ANNOUNCEMENT, in.title(), in.course());
            a.setAttachmentId(stored.getId());
        }
        a = announcements.save(a);
        String prefix = in.priority() == AnnouncementPriority.URGENT ? "Urgent: " : "";
        notifications.notifyAllStudents(prefix + "New announcement from " + author.getFullName(), in.title(), "announcements");
        return views(List.of(a)).get(0);
    }

    @Transactional
    public Views.AnnouncementView update(long facultyId, long id, Input raw) {
        Announcement a = owned(facultyId, id);
        Input in = clean(raw);
        a.update(in.title(), in.body(), in.category(), in.priority(), in.course(), in.pinned());
        return views(List.of(a)).get(0);
    }

    @Transactional
    public void delete(long facultyId, long id) {
        announcements.delete(owned(facultyId, id));
    }

    private Announcement owned(long facultyId, long id) {
        Announcement a = announcements.findById(id).orElseThrow(() -> new NoSuchElementException("Announcement not found"));
        if (!a.getFacultyId().equals(facultyId)) throw new SecurityException("You can only change announcements you posted");
        return a;
    }
}
