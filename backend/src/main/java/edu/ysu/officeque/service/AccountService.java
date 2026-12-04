package edu.ysu.officeque.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import edu.ysu.officeque.domain.FacultyProfile;
import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.PasswordPolicy;
import edu.ysu.officeque.policy.YsuEmailPolicy;
import edu.ysu.officeque.repository.FacultyProfileRepository;
import edu.ysu.officeque.repository.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final String[] COLORS = {"#9E1B32", "#2F5D8A", "#3C7A5A", "#8A5A2F", "#5B4A8A", "#2F7A7A", "#7A2F5D"};
    private final UserAccountRepository users;
    private final FacultyProfileRepository faculty;
    private final PasswordEncoder encoder;
    private final YsuEmailPolicy emails = new YsuEmailPolicy();
    private final PasswordPolicy passwords = new PasswordPolicy();
    private final SecureRandom random = new SecureRandom();

    public AccountService(UserAccountRepository users, FacultyProfileRepository faculty, PasswordEncoder encoder) {
        this.users = users;
        this.faculty = faculty;
        this.encoder = encoder;
    }

    /** Resolves the signed-in account; rejects deactivated accounts on every request. */
    @Transactional(readOnly = true)
    public UserAccount current(Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Sign in to continue");
        }
        UserAccount account = users.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new SecurityException("No OfficeQue account exists for " + auth.getName()));
        if (!account.isActive()) throw new SecurityException("This account has been deactivated");
        return account;
    }

    public Views.Me me(UserAccount u) {
        return new Views.Me(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(), u.getFacultyProfileId(),
                u.getProgram(), Views.initials(u.getFullName()));
    }

    public UserAccount requireRole(UserAccount u, Role role) {
        if (u.getRole() != role) {
            throw new SecurityException(switch (role) {
                case STUDENT -> "Only students can do this";
                case FACULTY -> "Only faculty members can do this";
                case ADMIN -> "Administrator access required";
            });
        }
        return u;
    }

    public long facultyIdOf(UserAccount u) {
        requireRole(u, Role.FACULTY);
        if (u.getFacultyProfileId() == null) throw new SecurityException("This faculty account has no directory profile");
        return u.getFacultyProfileId();
    }

    @Transactional
    public UserAccount register(String fullName, String email, String password, String program) {
        String normalized = emails.normalize(email);
        emails.requireStudentAddress(normalized);
        String name = Text.required(fullName, 120, "Full name");
        if (name.length() < 3) throw new IllegalArgumentException("Enter your full name");
        passwords.validate(password, normalized);
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw new BusinessConflictException("An account already exists for " + normalized + ". Sign in instead.");
        }
        return users.save(new UserAccount(normalized, encoder.encode(password), name, Role.STUDENT,
                Text.optional(program, 120)));
    }

    @Transactional
    public void recordLogin(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(u -> u.setLastLoginAt(Instant.now()));
    }

    @Transactional
    public void changePassword(UserAccount u, String currentPassword, String newPassword) {
        UserAccount account = users.findById(u.getId()).orElseThrow();
        if (currentPassword == null || !encoder.matches(currentPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("Your current password is incorrect");
        }
        passwords.validate(newPassword, account.getEmail());
        if (encoder.matches(newPassword, account.getPasswordHash())) {
            throw new IllegalArgumentException("Choose a password you have not used for this account");
        }
        account.setPasswordHash(encoder.encode(newPassword));
    }

    // ----- administrator operations -----

    @Transactional(readOnly = true)
    public List<Views.AccountView> listAccounts() {
        return users.findAllByOrderByRoleAscFullNameAsc().stream().map(AccountService::view).toList();
    }

    @Transactional
    public Views.AccountView setActive(UserAccount admin, long userId, boolean active) {
        UserAccount target = users.findById(userId).orElseThrow(() -> new NoSuchElementException("Account not found"));
        if (target.getId().equals(admin.getId()) && !active) {
            throw new BusinessConflictException("You cannot deactivate your own administrator account");
        }
        target.setActive(active);
        return view(target);
    }
    @Transactional
public Views.TempPassword createStudent(
        String fullName, String email, String program) {

    String temp = java.util.UUID.randomUUID().toString() + "A1!";

    UserAccount account = register(
        fullName, email, temp, program
    );

    return new Views.TempPassword(
        account.getId(),
        account.getEmail(),
        temp
    );
}
    @Transactional
    public Views.TempPassword createFaculty(String fullName, String email, String title, String department,
                                            String office) {
        String normalized = emails.normalize(email);
        if (emails.eligibleRole(normalized) != Role.FACULTY) {
            throw new IllegalArgumentException("Faculty accounts need an @ysu.edu address");
        }
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw new BusinessConflictException("An account already exists for " + normalized);
        }
        String name = Text.required(fullName, 120, "Full name");
        String temp = temporaryPassword();
        UserAccount account = users.save(new UserAccount(normalized, encoder.encode(temp), name, Role.FACULTY, null));
        FacultyProfile profile = new FacultyProfile(name, Text.optional(title, 120),
                Text.optional(department, 120) == null ? "Computer Science and Information Technology" : department.trim(),
                normalized, null, Text.optional(office, 160), COLORS[(int) (faculty.count() % COLORS.length)]);
        profile.setUserId(account.getId());
        profile = faculty.save(profile);
        account.setFacultyProfileId(profile.getId());
        return new Views.TempPassword(account.getId(), normalized, temp);
    }

    @Transactional
    public Views.TempPassword resetPassword(long userId) {
        UserAccount target = users.findById(userId).orElseThrow(() -> new NoSuchElementException("Account not found"));
        String temp = temporaryPassword();
        target.setPasswordHash(encoder.encode(temp));
        return new Views.TempPassword(target.getId(), target.getEmail(), temp);
    }

    private String temporaryPassword() {
        String letters = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
        StringBuilder sb = new StringBuilder("Oq");
        for (int i = 0; i < 6; i++) sb.append(letters.charAt(random.nextInt(letters.length())));
        sb.append(random.nextInt(10)).append(random.nextInt(10)).append('!');
        return sb.toString();
    }

    static Views.AccountView view(UserAccount u) {
        return new Views.AccountView(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(), u.isActive(),
                u.getProgram(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
