
package edu.ysu.officeque.web;

import java.util.Locale;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.LoginAttemptTracker;
import edu.ysu.officeque.service.AccountService;
import edu.ysu.officeque.service.EmailVerificationService;
import edu.ysu.officeque.service.TooManyAttemptsException;
import edu.ysu.officeque.service.Views;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final SecurityContextRepository contexts;
    private final AccountService accounts;
    private final LoginAttemptTracker attempts;
    private final EmailVerificationService otp;

    private final boolean sso;
    private final boolean demo;
    private final boolean registrationEnabled;

    public AuthController(
            AuthenticationManager authManager,
            SecurityContextRepository contexts,
            AccountService accounts,
            LoginAttemptTracker attempts,
            EmailVerificationService otp,
            @Value("${officeque.sso.enabled:false}") boolean sso,
            Environment env) {

        this.authManager = authManager;
        this.contexts = contexts;
        this.accounts = accounts;
        this.attempts = attempts;
        this.otp = otp;
        this.sso = sso;

        this.demo = env.matchesProfiles("demo")
                && !env.matchesProfiles("production");

        this.registrationEnabled =
                !env.matchesProfiles("production");
    }

    public record LoginRequest(
            String email,
            String password) { }

    public record RegisterRequest(
            String fullName,
            String email,
            String password,
            String program,
            String code) { }

    public record OtpRequest(String email) { }

    public record PasswordRequest(
            String currentPassword,
            String newPassword) { }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of(
                "ssoEnabled", sso,
                "demoMode", demo,
                "otpEnabled", otp.isEnabled(),
                "studentDomain", "student.ysu.edu",
                "facultyDomain", "ysu.edu"
        );
    }

    @PostMapping("/otp/send")
    public Map<String, String> sendOtp(
            @RequestBody OtpRequest body) {

        otp.sendCode(body.email());

        return Map.of(
                "message",
                "If eligible, a verification code will be sent. "
                + "Please check your inbox and junk folder."
        );
    }

    @PostMapping("/login")
    public Views.Me login(
            @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {

        String email = body.email() == null
                ? ""
                : body.email().trim().toLowerCase(Locale.ROOT);

        if (email.isEmpty() || body.password() == null
                || body.password().isEmpty()) {

            throw new IllegalArgumentException(
                    "Enter your YSU email and password");
        }

        if (attempts.isLocked(email)) {

            throw new TooManyAttemptsException(
                    "Too many failed sign-in attempts. Try again in "
                    + attempts.minutesRemaining(email)
                    + " minute(s).");
        }

        Authentication auth;

        try {
            auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email, body.password()));

        } catch (DisabledException ex) {

            throw new SecurityException(
                    "This account has been deactivated. "
                    + "Contact the OfficeQue administrator.");

        } catch (AuthenticationException ex) {

            attempts.recordFailure(email);

            if (attempts.isLocked(email)) {
                throw new TooManyAttemptsException(
                        "Too many failed sign-in attempts. Try again in "
                        + attempts.minutesRemaining(email)
                        + " minute(s).");
            }

            throw new BadCredentialsException("bad");
        }

        attempts.recordSuccess(email);
        establish(auth, request, response);
        accounts.recordLogin(email);

        return accounts.me(accounts.current(auth));
    }

    @PostMapping("/register")
    public ResponseEntity<Views.Me> register(
            @RequestBody RegisterRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {

        UserAccount created;

        if (otp.isEnabled()) {

            created = otp.registerVerified(
                    body.fullName(),
                    body.email(),
                    body.password(),
                    body.program(),
                    body.code()
            );

        } else {

            if (!registrationEnabled) {
                throw new SecurityException(
                        "Public registration is disabled. "
                        + "Contact the OfficeQue administrator.");
            }

            created = accounts.register(
                    body.fullName(),
                    body.email(),
                    body.password(),
                    body.program()
            );
        }

        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        created.getEmail(), body.password()));

        establish(auth, request, response);
        accounts.recordLogin(created.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accounts.me(created));
    }

    private void establish(
            Authentication auth,
            HttpServletRequest request,
            HttpServletResponse response) {

        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(auth);

        SecurityContextHolder.setContext(context);

        contexts.saveContext(context, request, response);
    }

    @GetMapping("/me")
    public Views.Me me(Authentication auth) {
        return accounts.me(accounts.current(auth));
    }

    @PostMapping("/password")
    public ResponseEntity<Void> password(
            @RequestBody PasswordRequest body,
            Authentication auth) {

        accounts.changePassword(
                accounts.current(auth),
                body.currentPassword(),
                body.newPassword());

        return ResponseEntity.noContent().build();
    }
}
