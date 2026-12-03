package com.duc.crqa.testcase.service;

import com.duc.crqa.common.enums.Priority;
import com.duc.crqa.common.enums.TestCaseReviewStatus;
import com.duc.crqa.common.enums.TestCaseStatus;
import com.duc.crqa.common.exception.WorkflowException;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.entity.CrTestbook;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.cr.repository.CrTestbookRepository;
import com.duc.crqa.testcase.dto.TestCaseForm;
import com.duc.crqa.testcase.entity.TestCase;
import com.duc.crqa.testcase.repository.TestCaseRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates a change request's test cases from the "Test Scenarios" sheets (Test Scenarios 1, Test Scenarios 2 ...) of
 * its stored testbook, once the CR's QA
 * Lead has accepted the testbook (see {@link #ACCEPTED}).
 *
 * <p>Each scenario row becomes a test case: Summary -> title, Description, Type, Test Steps, Expected Result,
 * Conditions -> precondition, Priority, Labels, Issue Type, Issue Link and Status Comments. Story Link and Epic Link
 * always come from the change request, as for every test case. "Portal Status" (PASS, FAIL, BLOCKED, NOT_EXECUTED,
 * NOT_APPLICABLE — also written "Pass", "Not Executed", "N/A" ...) becomes the test case's portal status; blank means
 * Not executed.
 *
 * <p>The testbook <strong>replaces</strong> the change request's test cases: every row is checked first (nothing
 * changes if any row has a problem), then the existing test cases are archived and deleted (their history goes to the
 * archive and bugs that pointed at them are unlinked, as for any test case deletion) and the new ones are created —
 * all in one transaction, so a failure part-way leaves the existing test cases untouched. A Summary repeated within
 * the sheet is created once.
 */
@Service
public class TestbookTestCaseImportService {

    private static final Logger log = LoggerFactory.getLogger(TestbookTestCaseImportService.class);

    /** Review statuses meaning the QA Lead has accepted the testbook. */
    public static final Set<TestCaseReviewStatus> ACCEPTED = EnumSet.of(TestCaseReviewStatus.PENDING_SA_LEAD,
            TestCaseReviewStatus.PENDING_DDM, TestCaseReviewStatus.PENDING_BUSINESS, TestCaseReviewStatus.CLOSED);

    /** Longest value each field can hold. */
    private static final Map<String, Integer> MAX_LENGTH = Map.of(
            "title", 500, "description", 4000, "precondition", 4000, "testSteps", 4000, "expectedResult", 4000,
            "labels", 500, "issueType", 50, "issueLink", 100, "testType", 50, "statusComments", 4000);
    private static final Map<String, String> LABELS = Map.of(
            "title", "Summary", "description", "Description", "precondition", "Conditions", "testSteps", "Test Steps",
            "expectedResult", "Expected Result", "labels", "Labels", "issueType", "Issue Type",
            "issueLink", "Issue Link", "testType", "Type", "statusComments", "Status Comments");

    private final CrTestbookRepository testbookRepository;
    private final ChangeRequestRepository changeRequestRepository;
    private final TestCaseRepository testCaseRepository;
    private final TestCaseService testCaseService;
    private final TestCaseAutoBugService autoBugService;

    public TestbookTestCaseImportService(CrTestbookRepository testbookRepository,
                                         ChangeRequestRepository changeRequestRepository,
                                         TestCaseRepository testCaseRepository,
                                         TestCaseService testCaseService,
                                         TestCaseAutoBugService autoBugService) {
        this.testbookRepository = testbookRepository;
        this.changeRequestRepository = changeRequestRepository;
        this.testCaseRepository = testCaseRepository;
        this.testCaseService = testCaseService;
        this.autoBugService = autoBugService;
    }

    /** The outcome: test cases created, existing test cases replaced, and repeated rows skipped. */
    /** {@code sheetName}: the scenario sheets read, e.g. "Test Scenarios 1, Test Scenarios 2". */
    public record Result(String crNumber, String fileName, String sheetName, int created, int replaced,
                         int skippedDuplicates, int bugsCreated, int bugsRemoved) {

        public String summary() {
            return crNumber + ": " + replaced + " existing test case(s) replaced by " + created
                    + " created from " + fileName + " (" + sheetName + ")"
                    + (bugsCreated == 0 ? "" : "; " + bugsCreated + " bug(s) raised for failed test cases")
                    + (bugsRemoved == 0 ? "" : "; " + bugsRemoved + " automatic bug(s) of the replaced test cases removed")
                    + (skippedDuplicates == 0 ? "" : "; " + skippedDuplicates + " repeated Summary row(s) skipped");
        }
    }

    /** Change requests whose testbook has been accepted by the QA Lead, ordered by epic number. */
    @Transactional(readOnly = true)
    public List<ChangeRequest> eligibleChangeRequests() {
        List<ChangeRequest> result = new ArrayList<>();
        for (ChangeRequest cr : changeRequestRepository.findAllById(new HashSet<>(testbookRepository.findAllCrIds()))) {
            if (cr.getTcReviewStatus() != null && ACCEPTED.contains(cr.getTcReviewStatus())) {
                result.add(cr);
            }
        }
        result.sort(Comparator.comparing(ChangeRequest::getCrNumber, Comparator.nullsLast(String::compareTo))
                .thenComparing(ChangeRequest::getCrName, Comparator.nullsLast(String::compareTo)));
        return result;
    }

    /**
     * Replaces the change request's test cases with the scenarios of its accepted testbook.
     *
     * @throws WorkflowException when the review is not accepted, there is no testbook, the sheet cannot be read, any
     *                           row has a problem, or nothing could be created — in every case nothing is changed
     */
    @Transactional(rollbackFor = Exception.class)
    public Result createFromTestbook(Long crId) {
        ChangeRequest cr = changeRequestRepository.findById(crId)
                .orElseThrow(() -> new WorkflowException("Change request not found: " + crId));
        if (cr.getTcReviewStatus() == null || !ACCEPTED.contains(cr.getTcReviewStatus())) {
            throw new WorkflowException("The testbook of " + cr.getCrNumber() + " has not been accepted by the QA "
                    + "Lead yet (review status: " + (cr.getTcReviewStatus() == null ? "Not submitted"
                    : cr.getTcReviewStatus().label()) + ")");
        }
        CrTestbook testbook = testbookRepository.findFirstByCrIdOrderByUploadedAtDescIdDesc(crId)
                .orElseThrow(() -> new WorkflowException(cr.getCrNumber() + " has no testbook stored"));

        TestbookSheetReader.Scenarios scenarios;
        try {
            scenarios = TestbookSheetReader.read(testbook.getContent());
        } catch (IllegalArgumentException ex) {
            throw new WorkflowException(testbook.getFileName() + ": " + ex.getMessage());
        }

        // 1. Check every row before anything changes.
        List<TestCaseForm> forms = new ArrayList<>();
        List<TestCaseStatus> statuses = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> titles = new HashSet<>();
        int skippedDuplicates = 0;
        for (TestbookSheetReader.ScenarioRow row : scenarios.rows()) {
            try {
                TestCaseForm form = toForm(cr, row);
                TestCaseStatus status = portalStatus(row.get("portalStatus"));
                if (titles.add(titleKey(form.getTitle()))) {
                    forms.add(form);
                    statuses.add(status);
                } else {
                    skippedDuplicates++;
                }
            } catch (IllegalArgumentException ex) {
                errors.add(row.location() + ": " + ex.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            int shown = Math.min(5, errors.size());
            throw new WorkflowException("Nothing was changed: fix " + errors.size() + " row(s) of " + testbook.getFileName()
                    + " and send it for review again. "
                    + String.join("; ", errors.subList(0, shown))
                    + (errors.size() > shown ? " (and " + (errors.size() - shown) + " more)" : ""));
        }
        if (forms.isEmpty()) {
            throw new WorkflowException("Nothing was changed: the Test Scenarios sheets of "
                    + testbook.getFileName() + " have no scenarios");
        }

        // 2. Archive and delete the existing test cases, 3. create the new ones — one transaction.
        List<Long> existingIds = new ArrayList<>();
        for (TestCase testCase : testCaseRepository.findByCrIdOrderByIdAsc(crId)) {
            existingIds.add(testCase.getId());
        }
        try {
            // The automatic bugs of the test cases being replaced go too, so re-importing never piles up bugs.
            int bugsRemoved = autoBugService.removeForTestCases(existingIds);
            int replaced = testCaseService.deleteAll(existingIds);
            int bugsCreated = 0;
            for (int i = 0; i < forms.size(); i++) {
                TestCase created = testCaseService.create(forms.get(i), statuses.get(i));
                if (statuses.get(i) == TestCaseStatus.FAIL && autoBugService.createForFailedTestCase(created) != null) {
                    bugsCreated++;
                }
            }
            log.info("Replaced {} test case(s) of {} with {} from testbook {} ({} bug(s) raised, {} removed)",
                    replaced, cr.getCrNumber(), forms.size(), testbook.getFileName(), bugsCreated, bugsRemoved);
            return new Result(cr.getCrNumber(), testbook.getFileName(), scenarios.sheetLabel(), forms.size(),
                    replaced, skippedDuplicates, bugsCreated, bugsRemoved);
        } catch (RuntimeException ex) {
            log.warn("Replacing the test cases of {} from testbook {} failed; nothing was changed", cr.getCrNumber(),
                    testbook.getFileName(), ex);
            throw new WorkflowException("Nothing was changed: the test cases could not be replaced ("
                    + ex.getMessage() + ")");
        }
    }

    /** One scenario row as a test case form, checked against the field limits. */
    static TestCaseForm toForm(ChangeRequest cr, TestbookSheetReader.ScenarioRow row) {
        String title = row.get("title");
        if (title == null) {
            throw new IllegalArgumentException("Summary is empty");
        }
        TestCaseForm form = new TestCaseForm();
        form.setCrId(cr.getId());
        // A Summary wrapped onto several lines in Excel becomes one line.
        form.setTitle(checked("title", title.replaceAll("\\s*\\n\\s*", "")));
        form.setDescription(checked("description", row.get("description")));
        form.setPrecondition(checked("precondition", row.get("precondition")));
        form.setTestSteps(checked("testSteps", row.get("testSteps")));
        form.setExpectedResult(checked("expectedResult", row.get("expectedResult")));
        form.setPriority(priority(row.get("priority")));
        form.setLabels(checked("labels", row.get("labels")));
        form.setIssueType(checked("issueType", row.get("issueType")));
        form.setIssueLink(checked("issueLink", row.get("issueLink")));
        form.setTestType(checked("testType", row.get("testType")));
        form.setStatusComments(checked("statusComments", row.get("statusComments")));
        return form;
    }

    private static String checked(String field, String value) {
        if (value != null && value.length() > MAX_LENGTH.get(field)) {
            throw new IllegalArgumentException(LABELS.get(field) + " is " + value.length()
                    + " characters long; the limit is " + MAX_LENGTH.get(field));
        }
        return value;
    }

    /**
     * The "Portal Status" cell as a test case status: PASS, FAIL, BLOCKED, NOT_EXECUTED or NOT_APPLICABLE, in any
     * case and with spaces or dashes ("Not Executed", "not-applicable"), plus Passed, Failed, N/A, NA and Not Run.
     * Blank means Not executed.
     */
    static TestCaseStatus portalStatus(String value) {
        if (value == null || value.isBlank()) {
            return TestCaseStatus.NOT_EXECUTED;
        }
        String key = value.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s\\-/]+", "_");
        switch (key) {
            case "PASSED": return TestCaseStatus.PASS;
            case "FAILED": return TestCaseStatus.FAIL;
            case "N_A": case "NA": return TestCaseStatus.NOT_APPLICABLE;
            case "NOT_RUN": case "NOTEXECUTED": return TestCaseStatus.NOT_EXECUTED;
            default: break;
        }
        try {
            return TestCaseStatus.valueOf(key);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Portal Status \"" + value + "\" is not one of PASS, FAIL, BLOCKED, "
                    + "NOT_EXECUTED, NOT_APPLICABLE");
        }
    }

    /** P1..P4, also accepting "p2" or "P2 - Medium"; blank means no priority. */
    private static Priority priority(String value) {
        if (value == null) {
            return null;
        }
        String token = value.trim().split("[\\s\\-]+")[0].toUpperCase(Locale.ROOT);
        try {
            return Priority.valueOf(token);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Priority \"" + value + "\" is not one of P1, P2, P3, P4");
        }
    }

    private static String titleKey(String title) {
        return title == null ? "" : title.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }
}
