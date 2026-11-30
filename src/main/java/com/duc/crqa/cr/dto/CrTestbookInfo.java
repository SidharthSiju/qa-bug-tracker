package com.duc.crqa.cr.dto;

import com.duc.crqa.common.enums.TestCaseReviewStage;
import java.time.LocalDateTime;

/** A testbook's details without its file bytes, for the Test Case Review card. */
public record CrTestbookInfo(Long id, String fileName, long sizeBytes, TestCaseReviewStage reviewStage,
                             String uploadedByName, LocalDateTime uploadedAt) {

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
