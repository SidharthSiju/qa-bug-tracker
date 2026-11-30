package com.duc.crqa.testcase.dto;

import java.time.LocalDateTime;

/** A test case document's details without its bytes, for the test case pages. */
public record TestCaseDocumentInfo(String fileName, long sizeBytes, String uploadedByName,
                                   LocalDateTime uploadedAt) {

    /** "84 KB", "1.2 MB". */
    public String sizeLabel() {
        if (sizeBytes < 1024) {
            return sizeBytes + " B";
        }
        if (sizeBytes < 1024 * 1024) {
            return Math.round(sizeBytes / 1024.0) + " KB";
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", sizeBytes / (1024.0 * 1024.0));
    }
}
