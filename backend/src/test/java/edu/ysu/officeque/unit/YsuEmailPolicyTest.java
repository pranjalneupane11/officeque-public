package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import edu.ysu.officeque.domain.Role;
import edu.ysu.officeque.policy.YsuEmailPolicy;
import org.junit.jupiter.api.Test;

class YsuEmailPolicyTest {
    private final YsuEmailPolicy policy = new YsuEmailPolicy();

    @Test
    void studentAddressIsNormalizedAndEligibleAsStudent() {
        String email = policy.normalize("  OqDemo.Student01@Student.YSU.edu ");
        assertEquals("oqdemo.student01@student.ysu.edu", email);
        assertEquals(Role.STUDENT, policy.eligibleRole(email));
    }

    @Test
    void facultyAddressIsEligibleAsFacultyButCannotSelfRegister() {
        String email = policy.normalize("oqdemo.faculty01@ysu.edu");
        assertEquals(Role.FACULTY, policy.eligibleRole(email));
        assertThrows(IllegalArgumentException.class, () -> policy.requireStudentAddress(email));
    }

    @Test
    void nonYsuAndLookalikeDomainsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> policy.normalize("someone@gmail.com"));
        assertThrows(IllegalArgumentException.class, () -> policy.normalize("someone@ysu.edu.evil.com"));
        assertThrows(IllegalArgumentException.class, () -> policy.normalize("someone@notysu.edu"));
    }

    @Test
    void malformedOrBlankAddressesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> policy.normalize(""));
        assertThrows(IllegalArgumentException.class, () -> policy.normalize("no-at-sign.ysu.edu"));
        assertThrows(IllegalArgumentException.class, () -> policy.normalize(null));
    }
}
