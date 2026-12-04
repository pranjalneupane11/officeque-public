package edu.ysu.officeque.policy;

import java.util.Locale;
import java.util.regex.Pattern;
import edu.ysu.officeque.domain.Role;

/**
 * Pure rule for YSU e-mail addresses. Students sign in with name@student.ysu.edu and
 * faculty/staff with name@ysu.edu. The domain decides which account type may be
 * self-registered; it never grants faculty or admin rights on its own (those are provisioned).
 */
public class YsuEmailPolicy {
    public static final String STUDENT_DOMAIN = "student.ysu.edu";
    public static final String STAFF_DOMAIN = "ysu.edu";
    private static final Pattern FORMAT = Pattern.compile("^[a-z0-9._%+-]{1,64}@[a-z0-9.-]+\\.[a-z]{2,}$");

    public String normalize(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Enter your YSU email address");
        }
        String value = email.trim().toLowerCase(Locale.ROOT);
        if (value.length() > 160 || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Enter a valid email address, for example jdoe01@student.ysu.edu");
        }
        if (!isYsu(value)) {
            throw new IllegalArgumentException("Use your YSU email address (@student.ysu.edu or @ysu.edu)");
        }
        return value;
    }

    public boolean isYsu(String normalized) {
        return normalized.endsWith("@" + STUDENT_DOMAIN) || normalized.endsWith("@" + STAFF_DOMAIN);
    }

    /** The account type an address is eligible for. */
    public Role eligibleRole(String normalized) {
        if (normalized.endsWith("@" + STUDENT_DOMAIN)) return Role.STUDENT;
        if (normalized.endsWith("@" + STAFF_DOMAIN)) return Role.FACULTY;
        throw new IllegalArgumentException("Use your YSU email address (@student.ysu.edu or @ysu.edu)");
    }

    /** Only students self-register; faculty accounts are created by an administrator. */
    public void requireStudentAddress(String normalized) {
        if (eligibleRole(normalized) != Role.STUDENT) {
            throw new IllegalArgumentException(
                    "Student registration requires an @student.ysu.edu address. Faculty accounts are created by the OfficeQue administrator.");
        }
    }
}
