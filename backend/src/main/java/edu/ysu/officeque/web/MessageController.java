package edu.ysu.officeque.web;

import java.util.List;
import java.util.Map;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.MessagingService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessagingService messaging;
    private final AccountService accounts;

    public MessageController(MessagingService messaging, AccountService accounts) {
        this.messaging = messaging;
        this.accounts = accounts;
    }

    @GetMapping("/contacts")
    public List<Views.Contact> contacts(Authentication auth) {
        return messaging.contacts(accounts.current(auth));
    }

    @GetMapping("/conversations")
    public List<Views.Conversation> conversations(Authentication auth) {
        return messaging.conversations(accounts.current(auth));
    }

    @GetMapping("/thread/{peerId}")
    public List<Views.MessageView> thread(@PathVariable long peerId, Authentication auth) {
        return messaging.thread(accounts.current(auth), peerId);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(Authentication auth) {
        return Map.of("unread", messaging.unread(accounts.current(auth)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Views.MessageView> send(@RequestParam long recipientId,
                                                  @RequestParam(required = false) String content,
                                                  @RequestParam(required = false) MultipartFile file,
                                                  Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(messaging.send(accounts.current(auth), recipientId, content, file));
    }

    public record TextMessage(Long recipientId, String content) { }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Views.MessageView> sendJson(@RequestBody TextMessage body, Authentication auth) {
        if (body.recipientId() == null) throw new IllegalArgumentException("Choose who to message");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(messaging.send(accounts.current(auth), body.recipientId(), body.content(), null));
    }
}
