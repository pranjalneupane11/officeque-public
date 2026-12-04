package edu.ysu.officeque.web;

import java.time.LocalDate;
import java.util.List;
import edu.ysu.officeque.domain.Availability;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.DirectoryService;
import edu.ysu.officeque.service.Views;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/faculty")
public class DirectoryController {
    private final DirectoryService directory;
    private final AccountService accounts;

    public DirectoryController(DirectoryService directory, AccountService accounts) {
        this.directory = directory;
        this.accounts = accounts;
    }

    @GetMapping
    public List<Views.FacultyCard> search(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) String availability) {
        return directory.search(search, availability);
    }

    @GetMapping("/{id}")
    public Views.FacultyDetail detail(@PathVariable long id) {
        return directory.detail(id);
    }

    @GetMapping("/{id}/hours")
    public List<Views.Hour> hours(@PathVariable long id) {
        directory.profile(id);
        return directory.hourViews(id);
    }

    @GetMapping("/{id}/slots")
    public List<Views.Slot> slots(@PathVariable long id,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestParam(defaultValue = "30") int minutes) {
        return directory.slots(id, date, minutes);
    }

    @GetMapping("/me")
    public Views.FacultyDetail mine(Authentication auth) {
        return directory.detail(accounts.facultyIdOf(accounts.current(auth)));
    }

    @PutMapping("/me/profile")
    public Views.FacultyDetail updateProfile(@RequestBody DirectoryService.ProfileInput body, Authentication auth) {
        return directory.updateProfile(accounts.facultyIdOf(accounts.current(auth)), body);
    }

    public record AvailabilityRequest(Availability availability, String statusMessage) { }

    @PatchMapping("/me/availability")
    public Views.FacultyCard availability(@RequestBody AvailabilityRequest body, Authentication auth) {
        return directory.setAvailability(accounts.facultyIdOf(accounts.current(auth)), body.availability(), body.statusMessage());
    }

    @PostMapping("/me/hours")
    public ResponseEntity<Views.Hour> addHour(@RequestBody DirectoryService.HourInput body, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(directory.addHour(accounts.facultyIdOf(accounts.current(auth)), body));
    }

    @PutMapping("/me/hours/{hourId}")
    public Views.Hour updateHour(@PathVariable long hourId, @RequestBody DirectoryService.HourInput body,
                                 Authentication auth) {
        return directory.updateHour(accounts.facultyIdOf(accounts.current(auth)), hourId, body);
    }

    @DeleteMapping("/me/hours/{hourId}")
    public ResponseEntity<Void> deleteHour(@PathVariable long hourId, Authentication auth) {
        directory.deleteHour(accounts.facultyIdOf(accounts.current(auth)), hourId);
        return ResponseEntity.noContent().build();
    }
}
