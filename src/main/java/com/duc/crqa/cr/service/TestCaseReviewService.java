package com.duc.crqa.cr.service;

import com.duc.crqa.audit.service.AuditService;
import com.duc.crqa.common.enums.Role;
import com.duc.crqa.common.enums.TestCaseReviewStage;
import com.duc.crqa.common.enums.TestCaseReviewStatus;
import com.duc.crqa.common.exception.WorkflowException;
import com.duc.crqa.cr.dto.CrTestbookInfo;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.entity.CrTestbook;
import com.duc.crqa.cr.repository.CrTestbookRepository;
import com.duc.crqa.notification.service.EmailAttachment;
import com.duc.crqa.user.entity.User;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.web.multipart.MultipartFile;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.notification.service.NotificationService;
import com.duc.crqa.security.CurrentUserService;
import com.duc.crqa.testcase.repository.TestCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TestCaseReviewService {

    private static final String ACTIVITY_TYPE = "TC_REVIEW";

    /** Testbook file types accepted with a review. */
    public static final String TESTBOOK_ACCEPT = ".xlsx,.xlsm,.xls";
    private static final Set<String> TESTBOOK_EXTENSIONS = Set.of("xlsx", "xlsm", "xls");
    /** Largest testbook accepted (also bounded by spring.servlet.multipart.max-file-size). */
    public static final long TESTBOOK_MAX_BYTES = 20L * 1024 * 1024;
    /** Longest rejection message a reviewer can write. */
    public static final int REJECTION_MESSAGE_MAX = 2000;

    private final ChangeRequestRepository changeRequestRepository;
    private final ChangeRequestService changeRequestService;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final TestCaseRepository testCaseRepository;
    private final CrTestbookRepository testbookRepository;
    private final com.duc.crqa.user.repository.UserRepository userRepository;

    public TestCaseReviewService(ChangeRequestRepository changeRequestRepository,
                                 ChangeRequestService changeRequestService,
                                 CurrentUserService currentUserService,
                                 NotificationService notificationService,
                                 AuditService auditService,
                                 TestCaseRepository testCaseRepository,
                                 CrTestbookRepository testbookRepository,
                                 com.duc.crqa.user.repository.UserRepository userRepository) {
        this.changeRequestRepository = changeRequestRepository;
        this.changeRequestService = changeRequestService;
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.testCaseRepository = testCaseRepository;
        this.testbookRepository = testbookRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void send(Long crId, TestCaseReviewStage stage) {
        send(crId, stage, null, false);
    }

    /**
     * Sends the test cases for review by {@code stage} — allowed only for the change request's QA — emailing the
     * change request's QA Lead, who alone can accept or reject it.
     *
     * <p>A testbook is required: either a newly uploaded file, which replaces the stored one (a change request keeps
     * only its latest testbook), or — with {@code attachCurrent}, the default on the review form — the stored testbook
     * attached again. Without either the review is refused before anything changes.
     */
    @Transactional
    public void send(Long crId, TestCaseReviewStage stage, MultipartFile testbook, boolean attachCurrent) {
        ChangeRequest cr = changeRequestService.getById(crId);
        if (statusOf(cr) == TestCaseReviewStatus.CLOSED) {
            throw new WorkflowException("The test case review is closed. Reopen it before sending again.");
        }
        if (!canSend(cr)) {
            throw new WorkflowException(cr.getQa() == null
                    ? "Set the QA on this change request first: only the CR's QA can send the test cases for review"
                    : "Only the CR's QA (" + cr.getQa().displayLabel() + ") can send the test cases for review");
        }
        // A review always goes out with a testbook: a newly chosen file, or the stored one re-attached.
        boolean newFile = testbook != null && !testbook.isEmpty();
        if (!newFile) {
            boolean hasStored = testbookRepository.existsByCrId(crId);
            if (!hasStored) {
                throw new WorkflowException("Attach the Excel testbook (" + TESTBOOK_ACCEPT
                        + ") before sending the test cases for review");
            }
            if (!attachCurrent) {
                throw new WorkflowException("Attach a testbook before sending for review: choose an Excel file or "
                        + "tick \"Attach current testbook\"");
            }
        }
        // Checked before anything changes, so a rejected file leaves the review untouched.
        CrTestbook stored = newFile ? toTestbook(cr, stage, testbook) : null;

        TestCaseReviewStatus target = stage.pendingStatus();
        String old = statusOf(cr).name();
        cr.setTcReviewStatus(target);
        changeRequestRepository.save(cr);

        EmailAttachment attachment = null;
        String activity = "ready for " + stage.activityLabel() + " review";
        if (stored != null) {
            String replaced = testbookRepository.findInfoByCrId(crId).stream()
                    .map(CrTestbookInfo::fileName).findFirst().orElse(null);
            testbookRepository.deleteByCrId(crId);   // only the latest testbook is kept
            stored = testbookRepository.save(stored);
            attachment = new EmailAttachment(stored.getFileName(), stored.getContentType(), stored.getContent());
            activity += " (new testbook " + stored.getFileName() + ")";
            auditService.record("TC_TESTBOOK_UPLOADED", "CHANGE_REQUEST", crId, replaced, stored.getFileName());
        } else if (attachCurrent) {
            CrTestbook current = testbookRepository.findFirstByCrIdOrderByUploadedAtDescIdDesc(crId).orElse(null);
            if (current != null) {
                current.setReviewStage(stage);   // the stage it was last sent with
                testbookRepository.save(current);
                attachment = new EmailAttachment(current.getFileName(), current.getContentType(),
                        current.getContent());
                activity += " (testbook " + current.getFileName() + ")";
            }
        }
        changeRequestService.addActivity(cr, ACTIVITY_TYPE, activity);
        auditService.record("TC_REVIEW_SENT", "CHANGE_REQUEST", crId, old, target.name());
        notificationService.notifyTestCaseReview(cr, stage, attachment);
    }

    /**
     * The reviewer of the pending stage rejects the testbook: the review becomes {@link TestCaseReviewStatus#REJECTED}
     * and the change request's QA (falling back to whoever uploaded the testbook when no QA is set) is emailed the
     * reviewer's message with the testbook attached. The QA Lead can then send the review again, with a corrected
     * testbook.
     *
     * @return the display name of the person notified, or {@code null} when there was nobody to notify
     */
    @Transactional
    public String reject(Long crId, String message) {
        ChangeRequest cr = changeRequestService.getById(crId);
        TestCaseReviewStage stage = statusOf(cr).stage();
        if (stage == null) {
            throw new WorkflowException("There is no test case review pending, so there is nothing to reject");
        }
        if (!canConfirm(cr)) {
            throw new WorkflowException(onlyQaLeadMessage(cr, "reject"));
        }
        String reason = message == null ? "" : message.trim();
        if (reason.isEmpty()) {
            throw new WorkflowException("Enter a message for the QA explaining why the testbook is rejected");
        }
        if (reason.length() > REJECTION_MESSAGE_MAX) {
            throw new WorkflowException("The rejection message is longer than " + REJECTION_MESSAGE_MAX
                    + " characters");
        }

        String old = statusOf(cr).name();
        cr.setTcReviewStatus(TestCaseReviewStatus.REJECTED);
        changeRequestRepository.save(cr);

        CrTestbook current = testbookRepository.findFirstByCrIdOrderByUploadedAtDescIdDesc(crId).orElse(null);
        EmailAttachment attachment = current == null ? null
                : new EmailAttachment(current.getFileName(), current.getContentType(), current.getContent());

        User recipient = cr.getQa();
        if (recipient == null && current != null && current.getUploadedBy() != null) {
            recipient = userRepository.findById(current.getUploadedBy()).orElse(null);
        }
        User reviewer = currentUserService.currentUser();
        String reviewerName = reviewer == null ? "the reviewer" : reviewer.displayLabel();

        changeRequestService.addActivity(cr, ACTIVITY_TYPE, "testbook"
                + (current == null ? "" : " " + current.getFileName()) + " rejected at "
                + stage.activityLabel() + " review by " + reviewerName + ": " + reason);
        auditService.record("TC_TESTBOOK_REJECTED", "CHANGE_REQUEST", crId, old,
                TestCaseReviewStatus.REJECTED.name() + ": " + reason);
        if (recipient != null) {
            notificationService.notifyTestbookRejected(cr, stage, recipient, reviewerName, reason, attachment);
        }
        return recipient == null ? null : recipient.displayLabel();
    }

    /** The change request's current testbook (metadata only), or {@code null} when none was uploaded. */
    @Transactional(readOnly = true)
    public CrTestbookInfo currentTestbook(Long crId) {
        List<CrTestbookInfo> testbooks = testbookRepository.findInfoByCrId(crId);
        return testbooks.isEmpty() ? null : testbooks.get(0);
    }

    /** One testbook of a change request, with its file, for download. */
    @Transactional(readOnly = true)
    public CrTestbook testbook(Long crId, Long testbookId) {
        return testbookRepository.findByIdAndCrId(testbookId, crId)
                .orElseThrow(() -> new com.duc.crqa.common.exception.ResourceNotFoundException(
                        "Testbook not found: " + testbookId));
    }

    private CrTestbook toTestbook(ChangeRequest cr, TestCaseReviewStage stage, MultipartFile file) {
        String name = cleanFileName(file.getOriginalFilename());
        int dot = name.lastIndexOf('.');
        String extension = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!TESTBOOK_EXTENSIONS.contains(extension)) {
            throw new WorkflowException("The testbook must be an Excel file (" + TESTBOOK_ACCEPT + "): " + name);
        }
        if (file.getSize() > TESTBOOK_MAX_BYTES) {
            throw new WorkflowException("The testbook is larger than " + (TESTBOOK_MAX_BYTES / (1024 * 1024))
                    + " MB: " + name);
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new WorkflowException("The testbook could not be read: " + ex.getMessage());
        }
        if (!looksLikeExcel(extension, content)) {
            throw new WorkflowException("The testbook " + name + " is not a valid Excel file");
        }
        User user = currentUserService.currentUser();
        CrTestbook testbook = new CrTestbook();
        testbook.setCrId(cr.getId());
        testbook.setReviewStage(stage);
        testbook.setFileName(name);
        testbook.setContentType(contentType(extension));
        testbook.setSizeBytes(content.length);
        testbook.setContent(content);
        testbook.setUploadedBy(user == null ? null : user.getId());
        testbook.setUploadedByName(user == null ? null : user.displayLabel());
        testbook.setUploadedAt(LocalDateTime.now());
        return testbook;
    }

    /** .xlsx/.xlsm are ZIP files ("PK\3\4"); .xls is an OLE2 compound file (D0 CF 11 E0). */
    private static boolean looksLikeExcel(String extension, byte[] content) {
        if (content.length < 4) {
            return false;
        }
        if ("xls".equals(extension)) {
            return (content[0] & 0xFF) == 0xD0 && (content[1] & 0xFF) == 0xCF
                    && (content[2] & 0xFF) == 0x11 && (content[3] & 0xFF) == 0xE0;
        }
        return content[0] == 'P' && content[1] == 'K' && content[2] == 3 && content[3] == 4;
    }

    private static String contentType(String extension) {
        return switch (extension) {
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "xlsm" -> "application/vnd.ms-excel.sheet.macroEnabled.12";
            default -> "application/vnd.ms-excel";
        };
    }

    /** The file name without any path a browser may send, and without characters that break a download header. */
    private static String cleanFileName(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\r\\n\"]", "").trim();
        if (name.isEmpty()) {
            name = "testbook.xlsx";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    @Transactional
    public void confirm(Long crId) {
        ChangeRequest cr = changeRequestService.getById(crId);
        TestCaseReviewStage stage = statusOf(cr).stage();
        if (stage == null) {
            throw new WorkflowException("There is no test case review pending confirmation");
        }
        if (!canConfirm(cr)) {
            throw new WorkflowException(onlyQaLeadMessage(cr, "accept"));
        }
        String old = statusOf(cr).name();
        TestCaseReviewStatus next = statusOf(cr).next();
        cr.setTcReviewStatus(next);
        changeRequestRepository.save(cr);

        changeRequestService.addActivity(cr, ACTIVITY_TYPE, stage.activityLabel() + " reviewed");
        auditService.record("TC_REVIEW_CONFIRMED", "CHANGE_REQUEST", crId, old, next.name());
    }

    @Transactional
    public void reopen(Long crId) {
        ChangeRequest cr = changeRequestService.getById(crId);
        if (statusOf(cr) != TestCaseReviewStatus.CLOSED) {
            throw new WorkflowException("Only a closed test case review can be reopened");
        }
        if (!canReopen(cr)) {
            throw new WorkflowException("You are not authorized to reopen the test case review");
        }
        String old = statusOf(cr).name();
        cr.setTcReviewStatus(TestCaseReviewStatus.PENDING_QA_LEAD);
        changeRequestRepository.save(cr);

        changeRequestService.addActivity(cr, ACTIVITY_TYPE, "Test case review reopened");
        auditService.record("TC_REVIEW_REOPENED", "CHANGE_REQUEST", crId, old,
                TestCaseReviewStatus.PENDING_QA_LEAD.name());
    }

    @Transactional(readOnly = true)
    /** Only the QA assigned to the change request attaches the testbook and sends the test cases for review. */
    public boolean canSend(ChangeRequest cr) {
        if (statusOf(cr) == TestCaseReviewStatus.CLOSED) {
            return false;
        }
        return isCurrentUser(cr.getQa()) || isAdmin();
    }

    @Transactional(readOnly = true)
    public boolean canConfirm(ChangeRequest cr) {
        TestCaseReviewStage stage = statusOf(cr).stage();
        if (stage == null) {
            return false;
        }
        // Only the QA Lead assigned to the change request accepts (confirms) or rejects a pending review, whatever
        // its stage.
        return isCurrentUser(cr.getQaLead()) || isAdmin();
    }

    /** True when the signed-in user is the QA Lead assigned to the change request. */
    @Transactional(readOnly = true)
    public boolean isAssignedQaLead(ChangeRequest cr) {
        return isCurrentUser(cr.getQaLead());
    }

    private static String onlyQaLeadMessage(ChangeRequest cr, String action) {
        return cr.getQaLead() == null
                ? "Set the QA Lead on this change request first: only the CR's QA Lead can " + action + " the review"
                : "Only the CR's QA Lead (" + cr.getQaLead().displayLabel() + ") can " + action + " the review";
    }

    /** True when {@code user} is the signed-in user. */
    private boolean isCurrentUser(User user) {
        Long currentUserId = currentUserService.currentUserId();
        return user != null && currentUserId != null && currentUserId.equals(user.getId());
    }
    
    private boolean isAdmin() {
    	Long currentUserId = currentUserService.currentUserId();
    	return userRepository.findById(currentUserId).orElseThrow().hasRole(Role.ADMIN);
    }

    @Transactional(readOnly = true)
    public boolean canReopen(ChangeRequest cr) {
        if (statusOf(cr) != TestCaseReviewStatus.CLOSED) {
            return false;
        }
        return isCurrentUser(cr.getQaLead()) || isAdmin();
    }

    private TestCaseReviewStatus statusOf(ChangeRequest cr) {
        return cr.getTcReviewStatus() == null ? TestCaseReviewStatus.NOT_SUBMITTED : cr.getTcReviewStatus();
    }
}
