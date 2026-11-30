package com.duc.crqa.testcase.service;

import com.duc.crqa.audit.service.AuditService;
import com.duc.crqa.common.exception.ResourceNotFoundException;
import com.duc.crqa.security.CurrentUserService;
import com.duc.crqa.testcase.dto.TestCaseDocumentInfo;
import com.duc.crqa.testcase.entity.TestCaseDocument;
import com.duc.crqa.testcase.repository.TestCaseDocumentRepository;
import com.duc.crqa.user.entity.User;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores the Word (.docx) document of a test case in the database: at most one per test case, replaced by a new
 * upload. Files are checked before anything is saved: a .docx extension, at most 20 MB, and real .docx content (a ZIP
 * package), not just a renamed file.
 */
@Service
public class TestCaseDocumentService {

    public static final String ACCEPT = ".docx";
    public static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final String DOCX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final TestCaseDocumentRepository documentRepository;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;

    public TestCaseDocumentService(TestCaseDocumentRepository documentRepository,
                                   CurrentUserService currentUserService,
                                   AuditService auditService) {
        this.documentRepository = documentRepository;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
    }

    /** A checked upload, ready to be stored once the test case exists. */
    public record PreparedDocument(String fileName, byte[] content) {
    }

    /**
     * Checks an upload. Returns {@code null} when no file was chosen.
     *
     * @throws IllegalArgumentException with a message for the user when the file is not an acceptable .docx
     */
    public PreparedDocument prepare(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String name = cleanFileName(file.getOriginalFilename());
        if (!name.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            throw new IllegalArgumentException("The document must be a Word .docx file: " + name);
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("The document is larger than " + (MAX_BYTES / (1024 * 1024))
                    + " MB: " + name);
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new IllegalArgumentException("The document could not be read: " + ex.getMessage());
        }
        // A .docx is a ZIP package ("PK\3\4").
        if (content.length < 4 || content[0] != 'P' || content[1] != 'K' || content[2] != 3 || content[3] != 4) {
            throw new IllegalArgumentException("The document " + name + " is not a valid .docx file");
        }
        return new PreparedDocument(name, content);
    }

    /** Stores the document of a test case, replacing the one it had. */
    @Transactional
    public void store(Long testCaseId, PreparedDocument document) {
        if (document == null) {
            return;
        }
        String replaced = documentRepository.findInfo(testCaseId).map(TestCaseDocumentInfo::fileName).orElse(null);
        TestCaseDocument entity = documentRepository.findById(testCaseId).orElseGet(TestCaseDocument::new);
        User user = currentUserService.currentUser();
        entity.setTestCaseId(testCaseId);
        entity.setFileName(document.fileName());
        entity.setContentType(DOCX_CONTENT_TYPE);
        entity.setSizeBytes(document.content().length);
        entity.setContent(document.content());
        entity.setUploadedBy(user == null ? null : user.getId());
        entity.setUploadedByName(user == null ? null : user.displayLabel());
        entity.setUploadedAt(LocalDateTime.now());
        documentRepository.save(entity);
        auditService.record("TEST_CASE_DOCUMENT_UPLOADED", "TEST_CASE", testCaseId, replaced, document.fileName());
    }

    /** Removes the document of a test case, if it has one. */
    @Transactional
    public void delete(Long testCaseId) {
        documentRepository.findInfo(testCaseId).ifPresent(info -> {
            documentRepository.deleteById(testCaseId);
            auditService.record("TEST_CASE_DOCUMENT_REMOVED", "TEST_CASE", testCaseId, info.fileName(), null);
        });
    }

    /** The document's details, or {@code null} when the test case has none. */
    @Transactional(readOnly = true)
    public TestCaseDocumentInfo info(Long testCaseId) {
        return documentRepository.findInfo(testCaseId).orElse(null);
    }

    /** The document with its file, for download. */
    @Transactional(readOnly = true)
    public TestCaseDocument get(Long testCaseId) {
        return documentRepository.findById(testCaseId)
                .orElseThrow(() -> new ResourceNotFoundException("This test case has no document"));
    }

    /** The file name without any path a browser may send, and without characters that break a download header. */
    private static String cleanFileName(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\r\\n\"]", "").trim();
        if (name.isEmpty()) {
            name = "document.docx";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }
}
