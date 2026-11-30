package com.duc.crqa.notification.service;

/** A file sent along with a notification email (e.g. the testbook of a test case review). */
public record EmailAttachment(String fileName, String contentType, byte[] content) {

    public String contentTypeOrDefault() {
        return contentType == null || contentType.isBlank() ? "application/octet-stream" : contentType;
    }
}
