
package edu.ysu.officeque.service;

import edu.ysu.officeque.domain.EmailVerification;
import edu.ysu.officeque.domain.UserAccount;
import edu.ysu.officeque.policy.YsuEmailPolicy;
import edu.ysu.officeque.repository.EmailVerificationRepository;
import edu.ysu.officeque.repository.UserAccountRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class EmailVerificationService {

    private final EmailVerificationRepository verifications;
    private final UserAccountRepository users;
    private final BrevoEmailService mail;
    private final AccountService accounts;
    private final TransactionTemplate transactions;

    private final SecureRandom random = new SecureRandom();
    private final YsuEmailPolicy emails = new YsuEmailPolicy();

    private final boolean enabled;
    private final String secret;

    private final Deque<Instant> dailyRequests =
            new ArrayDeque<>();

    public EmailVerificationService(
            EmailVerificationRepository verifications,
            UserAccountRepository users,
            BrevoEmailService mail,
            AccountService accounts,
            PlatformTransactionManager manager,
            @Value("${OFFICEQUE_OTP_ENABLED:false}")
            boolean enabled,
            @Value("${OFFICEQUE_OTP_SECRET:}")
            String secret) {

        this.verifications = verifications;
        this.users = users;
        this.mail = mail;
        this.accounts = accounts;
        this.transactions = new TransactionTemplate(manager);
        this.enabled = enabled;
        this.secret = secret;

        if (enabled && secret.getBytes(
                StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "OTP requires a strong secret.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new SecurityException(
                    "Email verification is currently disabled.");
        }
    }

    private String normalizeStudent(String email) {
        String normalized = emails.normalize(email);

        emails.requireStudentAddress(normalized);

        if (normalized.length() > 254) {
            throw new IllegalArgumentException(
                    "Invalid email address.");
        }

        return normalized;
    }

    public void sendCode(String email) {

        requireEnabled();

        String normalized = normalizeStudent(email);

        String code = reserveCode(normalized);

        if (code != null) {
            mail.sendVerificationCode(normalized, code);
        }
    }

    private synchronized String reserveCode(String email) {

        Instant now = Instant.now();

        while (!dailyRequests.isEmpty() &&
                !dailyRequests.peekFirst().isAfter(
                        now.minusSeconds(86400))) {
            dailyRequests.removeFirst();
        }

        if (dailyRequests.size() >= 100) {
            throw new TooManyAttemptsException(
                    "Daily verification limit reached. Try again later.");
        }

        String code = String.format(
                Locale.ROOT, "%06d",
                random.nextInt(1_000_000));

        String reserved = transactions.execute(status -> {

            if (users.existsByEmailIgnoreCase(email)) {
                return null;
            }

            EmailVerification verification =
                    verifications.findForUpdate(email)
                            .orElseGet(() ->
                                    new EmailVerification(email));

            if (verification.getLastSentAt() != null &&
                    now.isBefore(
                            verification.getLastSentAt()
                                    .plusSeconds(60))) {
                throw new TooManyAttemptsException(
                        "Please wait 60 seconds before requesting another code.");
            }

            if (verification.getWindowStartedAt() != null &&
                    now.isBefore(
                            verification.getWindowStartedAt()
                                    .plusSeconds(3600)) &&
                    verification.getSendCount() >= 3) {
                throw new TooManyAttemptsException(
                        "Too many verification requests. Try again later.");
            }

            verification.issue(hash(email, code), now);

            verifications.saveAndFlush(verification);

            return code;
        });

        if (reserved != null) {
            dailyRequests.addLast(now);
        }

        return reserved;
    }

    @Transactional(noRollbackFor = InvalidCodeException.class)
    public UserAccount registerVerified(
            String fullName,
            String email,
            String password,
            String program,
            String code) {

        requireEnabled();

        String normalized = normalizeStudent(email);

        EmailVerification verification =
                verifications.findForUpdate(normalized)
                        .orElseThrow(() ->
                                new InvalidCodeException(
                                        "Request a verification code first."));

        if (verification.getCodeHash() == null ||
                verification.getExpiresAt() == null ||
                !Instant.now().isBefore(
                        verification.getExpiresAt())) {
            throw new InvalidCodeException(
                    "Verification code expired. Request a new code.");
        }

        if (verification.getFailedAttempts() >= 5) {
            throw new InvalidCodeException(
                    "Too many incorrect attempts. Request a new code.");
        }

        boolean valid = code != null &&
                code.matches("[0-9]{6}") &&
                MessageDigest.isEqual(
                        verification.getCodeHash().getBytes(
                                StandardCharsets.UTF_8),
                        hash(normalized, code).getBytes(
                                StandardCharsets.UTF_8));

        if (!valid) {

            verification.recordFailure();

            if (verification.getFailedAttempts() >= 5) {
                verification.invalidate();
            }

            throw new InvalidCodeException(
                    "Incorrect verification code.");
        }

        UserAccount account = accounts.register(
                fullName, normalized, password, program);

        verification.invalidate();

        return account;
    }

    private String hash(String email, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));

            byte[] result = mac.doFinal(
                    (email + ":" + code).getBytes(
                            StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(result);

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to process verification code.");
        }
    }

    public static class InvalidCodeException
            extends IllegalArgumentException {

        public InvalidCodeException(String message) {
            super(message);
        }
    }
}
