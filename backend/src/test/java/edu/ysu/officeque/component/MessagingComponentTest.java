package edu.ysu.officeque.component;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import edu.ysu.officeque.domain.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

/** C5 — Messaging and attachments: MessageController + MessagingService + FileStorageService + FileTypePolicy + access checks. */
class MessagingComponentTest extends ComponentTestSupport {
    UserAccount prof, alex, jordan;
    static final byte[] PDF = "%PDF-1.7\n1 0 obj << >> endobj\n".getBytes(StandardCharsets.US_ASCII);

    @BeforeEach
    void setUp() {
        prof = professor("mprof", "Dr. Message Tester", "Example Hall 322");
        alex = student("alex31", "Alex Rivera");
        jordan = student("jordan32", "Jordan Lee");
    }

    @Test
    @DisplayName("C5-01 Student sends a message with a PDF; faculty sees it, downloads identical bytes, unread count clears and reply arrives")
    void sendWithAttachmentAndReply() throws Exception {
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("file", "A5-draft.pdf", "application/pdf", PDF))
                        .param("recipientId", String.valueOf(prof.getId())).param("content", "Could you review my draft?")
                        .with(as(alex)).with(csrf()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.attachment.name").value("A5-draft.pdf"));
        mvc.perform(get("/api/messages/unread-count").with(as(prof))).andExpect(jsonPath("$.unread").value(1));
        mvc.perform(get("/api/messages/thread/" + alex.getId()).with(as(prof)))
                .andExpect(jsonPath("$[0].content").value("Could you review my draft?"))
                .andExpect(jsonPath("$[0].mine").value(false));
        mvc.perform(get("/api/messages/unread-count").with(as(prof))).andExpect(jsonPath("$.unread").value(0));
        long fileId = messages.findAll().get(0).getAttachmentId();
        assertArrayEquals(PDF, mvc.perform(get("/api/files/" + fileId).with(as(prof))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
        mvc.perform(post("/api/messages").with(as(prof)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"recipientId\":" + alex.getId() + ",\"content\":\"Yes, join my Tuesday hours.\"}")).andExpect(status().isCreated());
        mvc.perform(get("/api/messages/conversations").with(as(alex)))
                .andExpect(jsonPath("$[0].peer.name").value("Dr. Message Tester"))
                .andExpect(jsonPath("$[0].unread").value(1));
        assertEquals(2, messages.count());
    }

    @Test
    @DisplayName("C5-02 A third student cannot read the private attachment and students cannot message each other")
    void privacyEnforced() throws Exception {
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("file", "grades.pdf", "application/pdf", PDF))
                .param("recipientId", String.valueOf(prof.getId())).with(as(alex)).with(csrf())).andExpect(status().isCreated());
        long fileId = files.findAll().get(0).getId();
        mvc.perform(get("/api/files/" + fileId).with(as(jordan))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Cannot read someone else's private attachment"));
        mvc.perform(get("/api/messages/thread/" + alex.getId()).with(as(jordan))).andExpect(status().isForbidden());
        mvc.perform(post("/api/messages").with(as(jordan)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":" + alex.getId() + ",\"content\":\"hi\"}"))
                .andExpect(status().isForbidden());
        assertEquals(1, messages.count());
    }

    @Test
    @DisplayName("C5-03 Disguised executable, disallowed type and empty message are rejected (400) with nothing stored")
    void invalidUploadsRejected() throws Exception {
        byte[] exe = new byte[]{'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0};
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("file", "notes.pdf", "application/pdf", exe))
                        .param("recipientId", String.valueOf(prof.getId())).with(as(alex)).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("The file contents do not match its .pdf extension"));
        mvc.perform(multipart("/api/messages").file(new MockMultipartFile("file", "setup.exe", "application/octet-stream", exe))
                        .param("recipientId", String.valueOf(prof.getId())).with(as(alex)).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/messages").param("recipientId", String.valueOf(prof.getId())).param("content", "   ")
                        .with(as(alex)).with(csrf()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Write a message or attach a file"));
        assertEquals(0, messages.count());
        assertEquals(0, files.count());
    }
}
