package edu.ysu.officeque.unit;

import static org.junit.jupiter.api.Assertions.*;

import edu.ysu.officeque.policy.FileTypePolicy;
import org.junit.jupiter.api.Test;

class FileTypePolicyTest {
    private final FileTypePolicy policy = new FileTypePolicy();
    private final byte[] pdf = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
    private final byte[] zip = {'P', 'K', 3, 4, 0, 0, 0, 0};

    @Test
    void genuinePdfAndPptxAccepted() {
        assertDoesNotThrow(() -> policy.validate("Week12.pdf", 2048, pdf));
        assertDoesNotThrow(() -> policy.validate("Slides.PPTX", 2048, zip));
    }

    @Test
    void sizeLimitBoundary() {
        assertDoesNotThrow(() -> policy.validate("big.pdf", FileTypePolicy.MAX_BYTES, pdf));
        assertThrows(IllegalArgumentException.class, () -> policy.validate("big.pdf", FileTypePolicy.MAX_BYTES + 1, pdf));
    }

    @Test
    void disguisedOrDisallowedFilesRejected() {
        byte[] exe = {'M', 'Z', 0, 0, 0, 0, 0, 0};
        assertThrows(IllegalArgumentException.class, () -> policy.validate("notes.pdf", 100, exe));
        assertThrows(IllegalArgumentException.class, () -> policy.validate("virus.exe", 100, exe));
        assertThrows(IllegalArgumentException.class, () -> policy.validate("noextension", 100, pdf));
    }
}
