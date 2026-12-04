package edu.ysu.officeque.web;

import java.util.List;
import edu.ysu.officeque.domain.AnnouncementCategory;
import edu.ysu.officeque.domain.AnnouncementPriority;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.AnnouncementService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {
    private final AnnouncementService service;
    private final AccountService accounts;

    public AnnouncementController(AnnouncementService service, AccountService accounts) {
        this.service = service;
        this.accounts = accounts;
    }

    @GetMapping
    public List<Views.AnnouncementView> list(@RequestParam(required = false) Long facultyId,
                                             @RequestParam(required = false) String category,
                                             @RequestParam(required = false) String search) {
        return service.list(facultyId, category, search);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Views.AnnouncementView> publish(@RequestParam(required = false) String title,
                                                          @RequestParam(required = false) String body,
                                                          @RequestParam(required = false) AnnouncementCategory category,
                                                          @RequestParam(required = false) AnnouncementPriority priority,
                                                          @RequestParam(required = false) String course,
                                                          @RequestParam(defaultValue = "false") boolean pinned,
                                                          @RequestParam(required = false) MultipartFile file,
                                                          Authentication auth) {
        UserAccount me = accounts.current(auth);
        long facultyId = accounts.facultyIdOf(me);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.publish(me, facultyId,
                new AnnouncementService.Input(title, body, category, priority, course, pinned), file));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Views.AnnouncementView> publishJson(@RequestBody AnnouncementService.Input body,
                                                              Authentication auth) {
        UserAccount me = accounts.current(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.publish(me, accounts.facultyIdOf(me), body, null));
    }

    @PutMapping("/{id}")
    public Views.AnnouncementView update(@PathVariable long id, @RequestBody AnnouncementService.Input body,
                                         Authentication auth) {
        return service.update(accounts.facultyIdOf(accounts.current(auth)), id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, Authentication auth) {
        service.delete(accounts.facultyIdOf(accounts.current(auth)), id);
        return ResponseEntity.noContent().build();
    }
}
