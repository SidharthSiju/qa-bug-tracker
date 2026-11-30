package com.duc.crqa.testcase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Marks a bug the application created automatically for a test case created as FAIL, so that bug — and only that
 * bug, never one raised by hand — is removed when the test case passes.
 */
@Entity
@Table(name = "IT_test_case_auto_bug")
@Getter
@Setter
@NoArgsConstructor
public class TestCaseAutoBug {

    @Id
    @Column(name = "bug_id")
    private Long bugId;

    @Column(name = "test_case_id", nullable = false)
    private Long testCaseId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public TestCaseAutoBug(Long bugId, Long testCaseId) {
        this.bugId = bugId;
        this.testCaseId = testCaseId;
        this.createdAt = LocalDateTime.now();
    }
}
