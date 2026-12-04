package edu.ysu.officeque.policy;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Allow-list of upload types plus a magic-byte check so a renamed executable is not accepted as a PDF. */
public class FileTypePolicy {
    public static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ZIP_BASED = Set.of("docx", "pptx", "xlsx");
    private static final Set<String> OLE_BASED = Set.of("doc", "ppt", "xls");
    private static final Set<String> TEXT = Set.of("txt", "csv", "md");
    public static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("png", "image/png"), Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("doc", "application/msword"), Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("txt", "text/plain"), Map.entry("csv", "text/csv"), Map.entry("md", "text/markdown"));

    public String extension(String filename) {
        if (filename == null || filename.isBlank() || filename.length() > 180 || !filename.contains(".")) {
            throw new IllegalArgumentException("The file needs a name with an extension, such as notes.pdf");
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!CONTENT_TYPES.containsKey(ext)) {
            throw new IllegalArgumentException("Allowed files: PDF, Word, PowerPoint, Excel, text, PNG and JPG");
        }
        return ext;
    }

    public void validate(String filename, long size, byte[] head) {
        if (size <= 0) throw new IllegalArgumentException("The selected file is empty");
        if (size > MAX_BYTES) throw new IllegalArgumentException("Files must be 10 MB or smaller");
        String ext = extension(filename);
        if (!matchesSignature(ext, head)) {
            throw new IllegalArgumentException("The file contents do not match its ." + ext + " extension");
        }
    }

    boolean matchesSignature(String ext, byte[] h) {
        if (h == null) return false;
        if (ext.equals("pdf")) return starts(h, 0x25, 0x50, 0x44, 0x46);
        if (ext.equals("png")) return starts(h, 0x89, 0x50, 0x4E, 0x47);
        if (ext.equals("jpg") || ext.equals("jpeg")) return starts(h, 0xFF, 0xD8, 0xFF);
        if (ZIP_BASED.contains(ext)) return starts(h, 0x50, 0x4B, 0x03, 0x04);
        if (OLE_BASED.contains(ext)) return starts(h, 0xD0, 0xCF, 0x11, 0xE0);
        if (TEXT.contains(ext)) {
            for (byte b : h) if (b == 0) return false;
            return true;
        }
        return false;
    }

    private static boolean starts(byte[] h, int... sig) {
        if (h.length < sig.length) return false;
        for (int i = 0; i < sig.length; i++) if ((h[i] & 0xFF) != sig[i]) return false;
        return true;
    }
}
