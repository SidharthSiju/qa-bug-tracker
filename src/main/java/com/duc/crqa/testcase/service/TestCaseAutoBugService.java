package com.duc.crqa.testcase.service;

import com.duc.crqa.bug.dto.BugForm;
import com.duc.crqa.bug.entity.Bug;
import com.duc.crqa.bug.service.BugService;
import com.duc.crqa.common.enums.DefectCategory;
import com.duc.crqa.common.enums.Priority;
import com.duc.crqa.common.enums.Severity;
import com.duc.crqa.common.enums.TestPhase;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.testcase.entity.TestCase;
import com.duc.crqa.testcase.entity.TestCaseAutoBug;
import com.duc.crqa.testcase.repository.TestCaseAutoBugRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The bug that goes with a failed test case: created automatically when a test case is created as FAIL (from a
 * testbook) and removed — through the normal bug deletion, so it is archived — when that test case passes. Only bugs
 * created here are ever removed automatically; bugs raised by hand are left alone.
 */
@Service
public class TestCaseAutoBugService {

    private static final Logger log = LoggerFactory.getLogger(TestCaseAutoBugService.class);

    private final BugService bugService;
    private final TestCaseAutoBugRepository autoBugRepository;

    public TestCaseAutoBugService(BugService bugService, TestCaseAutoBugRepository autoBugRepository) {
        this.bugService = bugService;
        this.autoBugRepository = autoBugRepository;
    }

    /** Creates the bug of a test case created as FAIL (once: a test case that already has one gets no second). */
    @Transactional
    public Bug createForFailedTestCase(TestCase testCase) {
        if (autoBugRepository.existsByTestCaseId(testCase.getId())) {
            return null;
        }
        Bug bug = bugService.create(toBugForm(testCase), List.of(), true);
        autoBugRepository.save(new TestCaseAutoBug(bug.getId(), testCase.getId()));
        log.info("Bug {} created for failed test case {}", bug.getBugNumber(), testCase.getTestCaseNumber());
        return bug;
    }

    /** Removes the automatic bug(s) of the given test cases, e.g. when they pass. Returns how many were removed. */
    @Transactional
    public int removeForTestCases(Collection<Long> testCaseIds) {
        if (testCaseIds == null || testCaseIds.isEmpty()) {
            return 0;
        }
        List<TestCaseAutoBug> links = autoBugRepository.findByTestCaseIdIn(testCaseIds);
        if (links.isEmpty()) {
            return 0;
        }
        List<Long> bugIds = new ArrayList<>();
        for (TestCaseAutoBug link : links) {
            bugIds.add(link.getBugId());
        }
        autoBugRepository.deleteAll(links);
        autoBugRepository.flush();
        int removed = bugService.deleteAll(bugIds);   // archived like any deleted bug
        log.info("Removed {} automatic bug(s) of test case(s) {}", removed, testCaseIds);
        return removed;
    }

    /** The bug, pre-filled like "raise a bug" from a failing test case. */
    private static BugForm toBugForm(TestCase testCase) {
        ChangeRequest cr = testCase.getCr();
        BugForm form = new BugForm();
        form.setCrId(cr.getId());
        form.setTestCaseId(testCase.getId());
        form.setTitle(limit("Test case failed: " + testCase.getTestCaseNumber() + " - " + testCase.getTitle(), 500));
        String description = testCase.getDescription() != null && !testCase.getDescription().isBlank()
                ? testCase.getDescription()
                : "Test case " + testCase.getTestCaseNumber() + " (" + testCase.getTitle() + ") failed.";
        form.setDescription(limit("Created automatically because test case " + testCase.getTestCaseNumber()
                + " was recorded as FAIL in the testbook. It is removed when the test case passes.\n\n"
                + description, 4000));
        form.setStepsToReproduce(limit(testCase.getTestSteps(), 4000));
        form.setExpectedResult(limit(testCase.getExpectedResult(), 4000));
        form.setActualResult(limit(testCase.getStatusComments() != null && !testCase.getStatusComments().isBlank()
                ? testCase.getStatusComments() : "Failed (recorded in the testbook)", 4000));
        form.setSeverity(Severity.MAJOR);
        form.setPriority(testCase.getPriority() == null ? Priority.P2 : testCase.getPriority());
        form.setEnvironment("SIT");
        form.setSprint(cr.getSprintName());
        form.setTestPhaseFound(TestPhase.SIT);
        form.setDefectCategory(DefectCategory.SIT_OPEN);
        return form;
    }

    private static String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
