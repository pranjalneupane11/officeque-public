package edu.ysu.officeque.policy;

import java.util.Locale;

/** Minimum password strength for locally stored (BCrypt-hashed) accounts. */
public class PasswordPolicy {
    public static final int MIN_LENGTH = 8;

    public void validate(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_LENGTH + " characters");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Password must be 72 characters or fewer");
        }
        if (password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Password must contain at least one letter and one number");
        }
        if (email != null && email.contains("@")) {
            String local = email.substring(0, email.indexOf('@')).toLowerCase(Locale.ROOT);
            if (local.length() >= 4 && password.toLowerCase(Locale.ROOT).contains(local)) {
                throw new IllegalArgumentException("Password must not contain your email name");
            }
        }
    }
}
