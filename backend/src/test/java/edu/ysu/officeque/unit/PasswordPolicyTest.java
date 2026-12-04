package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import edu.ysu.officeque.policy.PasswordPolicy;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {
    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void eightCharactersWithLetterAndDigitAccepted() {
        assertDoesNotThrow(() -> policy.validate("Penguin1", "jdoe01@student.ysu.edu"));
    }

    @Test
    void sevenCharactersRejectedAsBoundary() {
        assertThrows(IllegalArgumentException.class, () -> policy.validate("Pengu1n".substring(0, 7), null));
    }

    @Test
    void lettersOnlyOrPasswordContainingEmailNameRejected() {
        assertThrows(IllegalArgumentException.class, () -> policy.validate("OnlyLetters", null));
        assertThrows(IllegalArgumentException.class, () -> policy.validate("jdoe01rocks9", "jdoe01@student.ysu.edu"));
    }
}
