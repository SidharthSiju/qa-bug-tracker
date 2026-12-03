package com.duc.crqa.jira.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * The JIRA sync state of one change request: the JIRA status seen on the last sync, whether that status counts as
 * closed, and when the change request was last checked / last actually changed.
 *
 * <p>Kept outside {@code IT_change_request} on purpose: writing it never bumps the change request's optimistic-lock
 * version (so an hourly sync cannot make a user's open edit form fail), and the archive copy of change requests
 * ({@code SELECT t.*}) is unaffected. The row is deleted with its change request (ON DELETE CASCADE).
 */
@Entity
@Table(name = "IT_jira_cr_sync")
@Getter
@Setter
@NoArgsConstructor
public class JiraCrSyncState {

    @Id
    @Column(name = "cr_id")
    private Long crId;

    @Column(name = "jira_key", length = 100)
    private String jiraKey;

    @Column(name = "jira_status", length = 100)
    private String jiraStatus;

    /** The story's RFBT Date (JIRA customfield_10066), in this server's time zone. */
    @Column(name = "rfbt_date")
    private LocalDateTime rfbtDate;

    @Column(name = "closed_in_jira", nullable = false)
    private boolean closedInJira;

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    @Column(name = "last_changed_at")
    private LocalDateTime lastChangedAt;

    @Column(name = "sync_error", length = 1000)
    private String syncError;

    public JiraCrSyncState(Long crId) {
        this.crId = crId;
    }
}
