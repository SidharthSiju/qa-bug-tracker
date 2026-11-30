package com.duc.crqa.jira.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One JIRA sync run (manual or scheduled) with its counts, shown on the CR list and the JIRA Configuration screen. */
@Entity
@Table(name = "IT_jira_sync_run")
@Getter
@Setter
@NoArgsConstructor
public class JiraSyncRun {

    public static final String TRIGGER_MANUAL = "MANUAL";
    public static final String TRIGGER_SCHEDULED = "SCHEDULED";

    public static final String OUTCOME_RUNNING = "RUNNING";
    public static final String OUTCOME_SUCCESS = "SUCCESS";
    public static final String OUTCOME_PARTIAL = "PARTIAL";
    public static final String OUTCOME_FAILED = "FAILED";

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "IT_jira_sync_run_seq_gen")
    @SequenceGenerator(name = "IT_jira_sync_run_seq_gen", sequenceName = "IT_JIRA_SYNC_RUN_SEQ", allocationSize = 1)
    @Column(name = "id")
    private Long id;

    @Column(name = "trigger_type", nullable = false, length = 20)
    private String triggerType;

    @Column(name = "triggered_by", length = 100)
    private String triggeredBy;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @Column(name = "outcome", nullable = false, length = 20)
    private String outcome;

    @Column(name = "checked_count", nullable = false)
    private int checkedCount;

    @Column(name = "created_count", nullable = false)
    private int createdCount;

    @Column(name = "updated_count", nullable = false)
    private int updatedCount;

    @Column(name = "unchanged_count", nullable = false)
    private int unchangedCount;

    @Column(name = "not_found_count", nullable = false)
    private int notFoundCount;

    @Column(name = "failed_count", nullable = false)
    private int failedCount;

    @Column(name = "message", length = 4000)
    private String message;

    public boolean isScheduled() {
        return TRIGGER_SCHEDULED.equals(triggerType);
    }

    /** "2 imported, 12 checked: 3 updated, 8 unchanged, 1 not found in JIRA, 0 failed". */
    public String summary() {
        return createdCount + " imported, " + checkedCount + " checked: " + updatedCount + " updated, " + unchangedCount + " unchanged, "
                + notFoundCount + " not found in JIRA, " + failedCount + " failed";
    }

    public long durationSeconds() {
        return startedAt == null || finishedAt == null ? 0 : Duration.between(startedAt, finishedAt).toSeconds();
    }
}
