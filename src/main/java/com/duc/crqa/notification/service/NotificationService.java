package com.duc.crqa.notification.service;

import com.duc.crqa.bug.entity.Bug;
import com.duc.crqa.common.enums.SlaStatus;
import com.duc.crqa.common.enums.TestCaseReviewStage;
import com.duc.crqa.cr.entity.ChangeRequest;

public interface NotificationService {

    void notifyBugCreated(Bug bug);

    void notifyBugAssigned(Bug bug);

    void notifyBugFixed(Bug bug);

    void notifyBugReadyForRetest(Bug bug);

    void notifyBugReopened(Bug bug);

    void notifySlaBreach(Bug bug, SlaStatus slaStatus);

    void notifyCrReadyForQa(ChangeRequest cr);

    void notifyCrCompleted(ChangeRequest cr);

    void notifyCrUpdatedFromJira(ChangeRequest cr);

    /** The JIRA sync changed this change request; {@code changes} lists what changed, e.g. "description, HLD date". */
    void notifyCrSyncedFromJira(ChangeRequest cr, String changes);

    /** The change request's JIRA issue reached a closed status (sent once, when the status first turns closed). */
    void notifyCrClosedInJira(ChangeRequest cr, String jiraStatus);

    void notifyTestCaseReview(ChangeRequest cr, TestCaseReviewStage stage);

    /**
     * The test cases are ready for review by the given stage; the reviewer is emailed with the testbook attached
     * ({@code testbook} may be {@code null}).
     */
    void notifyTestCaseReview(ChangeRequest cr, TestCaseReviewStage stage, EmailAttachment testbook);

    /**
     * The reviewer rejected the testbook: {@code recipient} (the change request's QA) gets the reviewer's message,
     * with the rejected testbook attached when there is one.
     */
    void notifyTestbookRejected(ChangeRequest cr, TestCaseReviewStage stage, com.duc.crqa.user.entity.User recipient,
                                String reviewerName, String message, EmailAttachment testbook);
}
