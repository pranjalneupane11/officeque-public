
package edu.ysu.officeque.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "email_verifications")
public class EmailVerification {

    @Id
    @Column(length = 254, nullable = false)
    private String email;

    @Column(length = 64)
    private String codeHash;

    private Instant expiresAt;

    private Instant lastSentAt;

    private Instant windowStartedAt;

    @Column(nullable = false)
    private int sendCount;

    @Column(nullable = false)
    private int failedAttempts;

    protected EmailVerification() {
    }

    public EmailVerification(String email) {
        this.email = email;
    }

    public void issue(String codeHash, Instant now) {
        if (windowStartedAt == null ||
                !now.isBefore(windowStartedAt.plusSeconds(3600))) {
            windowStartedAt = now;
            sendCount = 0;
        }

        this.codeHash = codeHash;
        this.expiresAt = now.plusSeconds(300);
        this.lastSentAt = now;
        this.failedAttempts = 0;
        this.sendCount++;
    }

    public void recordFailure() {
        this.failedAttempts++;
    }

    public void invalidate() {
        this.codeHash = null;
        this.expiresAt = null;
    }

    public String getEmail() {
        return email;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getLastSentAt() {
        return lastSentAt;
    }

    public Instant getWindowStartedAt() {
        return windowStartedAt;
    }

    public int getSendCount() {
        return sendCount;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }
}
