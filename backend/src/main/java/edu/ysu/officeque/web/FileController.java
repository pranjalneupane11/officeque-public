package edu.ysu.officeque.web;

import java.util.List;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.FileStorageService;
import edu.ysu.officeque.service.Views;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final FileStorageService storage;
    private final AccountService accounts;

    public FileController(FileStorageService storage, AccountService accounts) {
        this.storage = storage;
        this.accounts = accounts;
    }

    @GetMapping("/materials")
    public List<Views.FileView> materials(@RequestParam(required = false) Long facultyId) {
        return storage.materials(facultyId);
    }

    @PostMapping(value = "/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Views.FileView> upload(@RequestParam MultipartFile file,
                                                 @RequestParam(required = false) String title,
                                                 @RequestParam(required = false) String course,
                                                 Authentication auth) {
        UserAccount me = accounts.current(auth);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(storage.publishMaterial(me, accounts.facultyIdOf(me), file, title, course));
    }

    @DeleteMapping("/materials/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, Authentication auth) {
        storage.deleteMaterial(accounts.facultyIdOf(accounts.current(auth)), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@PathVariable long id, Authentication auth) {
        var d = storage.load(accounts.current(auth), id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(d.file().getOriginalName(), java.nio.charset.StandardCharsets.UTF_8)
                                .build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(d.bytes());
    }
}
