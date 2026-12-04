package edu.ysu.officeque.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.FileScope;
import edu.ysu.officeque.domain.SharedFile;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.FileTypePolicy;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.SharedFileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Local file storage with type, size, signature and access checks. */
@Service
public class FileStorageService {
    private final SharedFileRepository files;
    private final FacultyProfileRepository faculty;
    private final NotificationService notifications;
    private final Path root;
    private final FileTypePolicy policy = new FileTypePolicy();

    public FileStorageService(SharedFileRepository files, FacultyProfileRepository faculty,
                              NotificationService notifications, @Value("${officeque.files.path}") String root) {
        this.files = files;
        this.faculty = faculty;
        this.notifications = notifications;
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public record Download(SharedFile file, byte[] bytes, String contentType) { }

    @Transactional
    public SharedFile store(MultipartFile upload, long ownerId, Long recipientId, Long facultyId, FileScope scope,
                            String title, String course) {
        if (upload == null || upload.isEmpty()) throw new IllegalArgumentException("The selected file is empty");
        String original = upload.getOriginalFilename() == null ? "" :
                Path.of(upload.getOriginalFilename().replace('\\', '/')).getFileName().toString().trim();
        byte[] head = new byte[8];
        int read;
        try (InputStream in = upload.getInputStream()) {
            read = in.readNBytes(head, 0, head.length);
        } catch (IOException e) {
            throw new IllegalArgumentException("The file could not be read");
        }
        policy.validate(original, upload.getSize(), read < head.length ? java.util.Arrays.copyOf(head, read) : head);
        String ext = policy.extension(original);
        String stored = UUID.randomUUID() + "." + ext;
        Path dest = root.resolve(stored);
        try {
            Files.createDirectories(root);
            try (InputStream in = upload.getInputStream()) {
                Files.copy(in, dest);
            }
            return files.save(new SharedFile(ownerId, recipientId, facultyId, scope,
                    Text.optional(title, 160) == null ? original : title.trim(), Text.optional(course, 40), original,
                    stored, FileTypePolicy.CONTENT_TYPES.get(ext), upload.getSize()));
        } catch (IOException | RuntimeException ex) {
            try { Files.deleteIfExists(dest); } catch (IOException ignored) { }
            if (ex instanceof RuntimeException re) throw re;
            throw new IllegalStateException("The file could not be saved");
        }
    }

    @Transactional
    public Views.FileView publishMaterial(UserAccount owner, long facultyId, MultipartFile upload, String title, String course) {
        SharedFile f = store(upload, owner.getId(), null, facultyId, FileScope.MATERIAL, title, course);
        notifications.notifyAllStudents("New course resource", owner.getFullName() + " shared " + f.getTitle() + ".", "resources");
        return view(f);
    }

    @Transactional(readOnly = true)
    public List<Views.FileView> materials(Long facultyId) {
        List<SharedFile> rows = facultyId == null ? files.findByScopeOrderByUploadedAtDesc(FileScope.MATERIAL)
                : files.findByFacultyIdAndScopeOrderByUploadedAtDesc(facultyId, FileScope.MATERIAL);
        Map<Long, FacultyProfile> profs = faculty.findAllById(rows.stream().map(SharedFile::getFacultyId).distinct().toList())
                .stream().collect(Collectors.toMap(FacultyProfile::getId, Function.identity()));
        return rows.stream().map(f -> view(f, profs.get(f.getFacultyId()))).toList();
    }

    @Transactional
    public void deleteMaterial(long facultyId, long fileId) {
        SharedFile f = files.findById(fileId).orElseThrow(() -> new NoSuchElementException("File not found"));
        if (f.getScope() != FileScope.MATERIAL || !belongsTo(f, facultyId)) {
            throw new SecurityException("You can only delete resources you published");
        }
        files.delete(f);
        try { Files.deleteIfExists(root.resolve(f.getStoredName()).normalize()); } catch (IOException ignored) { }
    }

    private static boolean belongsTo(SharedFile f, long facultyId) {
        return f.getFacultyId() != null && f.getFacultyId() == facultyId;
    }

    /** CHAT attachments: only sender and recipient. MATERIAL / ANNOUNCEMENT files: any signed-in user. */
    @Transactional(readOnly = true)
    public Download load(UserAccount user, long id) {
        SharedFile f = files.findById(id).orElseThrow(() -> new NoSuchElementException("File not found"));
        if (f.getScope() == FileScope.CHAT && !user.getId().equals(f.getOwnerId()) && !user.getId().equals(f.getRecipientId())) {
            throw new SecurityException("Cannot read someone else's private attachment");
        }
        Path path = root.resolve(f.getStoredName()).normalize();
        if (!path.startsWith(root)) throw new SecurityException("Invalid file path");
        if (!Files.isRegularFile(path)) throw new NoSuchElementException("This file is no longer in storage");
        try {
            return new Download(f, Files.readAllBytes(path), f.getContentType());
        } catch (IOException e) {
            throw new IllegalStateException("The file could not be read");
        }
    }

    public Views.FileView view(SharedFile f) {
        return view(f, f.getFacultyId() == null ? null : faculty.findById(f.getFacultyId()).orElse(null));
    }

    static Views.FileView view(SharedFile f, FacultyProfile prof) {
        if (f == null) return null;
        return new Views.FileView(f.getId(), f.getOriginalName(), f.getTitle(), f.getCourse(), f.getContentType(),
                f.getSizeBytes(), f.getScope().name(), f.getFacultyId(), prof == null ? null : prof.getName(), f.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public Views.FileView viewById(Long id) {
        if (id == null) return null;
        return files.findById(id).map(this::view).orElse(null);
    }
}
