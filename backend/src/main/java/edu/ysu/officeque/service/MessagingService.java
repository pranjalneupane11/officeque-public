package edu.ysu.officeque.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;
import edu.ysu.officeque.domain.DirectMessage;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.FileScope;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.SharedFile;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.repository.DirectMessageRepository;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.SharedFileRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Private student-faculty messaging with optional file attachments (FR-19..FR-21). */
@Service
public class MessagingService {
    private final DirectMessageRepository messages;
    private final UserAccountRepository users;
    private final FacultyProfileRepository faculty;
    private final SharedFileRepository files;
    private final FileStorageService storage;
    private final NotificationService notifications;

    public MessagingService(DirectMessageRepository messages, UserAccountRepository users,
                            FacultyProfileRepository faculty, SharedFileRepository files,
                            FileStorageService storage, NotificationService notifications) {
        this.messages = messages;
        this.users = users;
        this.faculty = faculty;
        this.files = files;
        this.storage = storage;
        this.notifications = notifications;
    }

    /** Conversations are allowed only between one student and one faculty member. */
    UserAccount peer(UserAccount me, long peerId) {
        UserAccount other = users.findById(peerId).orElseThrow(() -> new NoSuchElementException("Recipient not found"));
        boolean ok = (me.getRole() == Role.STUDENT && other.getRole() == Role.FACULTY)
                || (me.getRole() == Role.FACULTY && other.getRole() == Role.STUDENT);
        if (!ok) throw new SecurityException("Messages can only be sent between a student and a faculty member");
        if (!other.isActive()) throw new BusinessConflictException("This account is no longer active");
        return other;
    }

    Views.Contact contact(UserAccount u, Map<Long, FacultyProfile> profiles) {
        FacultyProfile p = u.getFacultyProfileId() == null ? null : profiles.get(u.getFacultyProfileId());
        String subtitle = u.getRole() == Role.FACULTY
                ? (p == null ? "Faculty" : (p.getOffice() == null ? p.getDepartment() : p.getOffice()))
                : (u.getProgram() == null ? "Student" : u.getProgram());
        return new Views.Contact(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(), subtitle,
                p == null ? "#3C4A5E" : p.getAvatarColor());
    }

    private Map<Long, FacultyProfile> profiles() {
        return faculty.findAll().stream().collect(Collectors.toMap(FacultyProfile::getId, Function.identity()));
    }

    @Transactional(readOnly = true)
    public List<Views.Contact> contacts(UserAccount me) {
        Role other = me.getRole() == Role.STUDENT ? Role.FACULTY : me.getRole() == Role.FACULTY ? Role.STUDENT : null;
        if (other == null) return List.of();
        var profiles = profiles();
        return users.findByRoleAndActiveTrueOrderByFullNameAsc(other).stream().map(u -> contact(u, profiles)).toList();
    }

    @Transactional(readOnly = true)
    public List<Views.Conversation> conversations(UserAccount me) {
        Map<Long, List<DirectMessage>> byPeer = new LinkedHashMap<>();
        for (DirectMessage m : messages.involving(me.getId())) {
            long peerId = m.getSenderId().equals(me.getId()) ? m.getRecipientId() : m.getSenderId();
            byPeer.computeIfAbsent(peerId, k -> new ArrayList<>()).add(m);
        }
        Map<Long, UserAccount> people = users.findAllById(byPeer.keySet()).stream()
                .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        var profiles = profiles();
        List<Views.Conversation> list = new ArrayList<>();
        byPeer.forEach((peerId, msgs) -> {
            UserAccount p = people.get(peerId);
            if (p == null) return;
            DirectMessage last = msgs.get(0);
            long unread = msgs.stream().filter(m -> m.getRecipientId().equals(me.getId()) && m.getReadAt() == null).count();
            String preview = last.getContent() == null || last.getContent().isBlank()
                    ? "Sent an attachment" : last.getContent();
            list.add(new Views.Conversation(contact(p, profiles), preview.length() > 120 ? preview.substring(0, 120) + "…" : preview,
                    last.getSentAt(), unread, last.getSenderId().equals(me.getId())));
        });
        return list;
    }

    @Transactional
    public List<Views.MessageView> thread(UserAccount me, long peerId) {
        peer(me, peerId);
        List<DirectMessage> rows = messages.conversation(me.getId(), peerId);
        rows.stream().filter(m -> m.getRecipientId().equals(me.getId())).forEach(DirectMessage::markRead);
        Map<Long, SharedFile> attachments = files.findAllById(rows.stream().map(DirectMessage::getAttachmentId)
                        .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(SharedFile::getId, Function.identity()));
        return rows.stream().map(m -> view(m, me.getId(),
                m.getAttachmentId() == null ? null : attachments.get(m.getAttachmentId()))).toList();
    }

    private static Views.MessageView view(DirectMessage m, long me, SharedFile file) {
        return new Views.MessageView(m.getId(), m.getSenderId(), m.getRecipientId(), m.getContent(), m.getSentAt(),
                m.getReadAt(), m.getSenderId() == me, FileStorageService.view(file, null));
    }

    @Transactional
    public Views.MessageView send(UserAccount me, long recipientId, String content, MultipartFile file) {
        UserAccount other = peer(me, recipientId);
        String text = content == null ? "" : content.trim();
        boolean hasFile = file != null && !file.isEmpty();
        if (text.isEmpty() && !hasFile) throw new IllegalArgumentException("Write a message or attach a file");
        if (text.length() > 2000) throw new IllegalArgumentException("Messages must be 2000 characters or fewer");
        SharedFile stored = hasFile ? storage.store(file, me.getId(), other.getId(), null, FileScope.CHAT, null, null) : null;
        DirectMessage saved = messages.save(new DirectMessage(me.getId(), other.getId(), text,
                stored == null ? null : stored.getId()));
        String preview = text.isEmpty() ? "Sent you a file: " + stored.getOriginalName() : text;
        notifications.notify(other.getId(), "New message from " + me.getFullName(), preview, "messages/" + me.getId());
        return view(saved, me.getId(), stored);
    }

    @Transactional(readOnly = true)
    public long unread(UserAccount me) {
        return messages.countByRecipientIdAndReadAtIsNull(me.getId());
    }
}
