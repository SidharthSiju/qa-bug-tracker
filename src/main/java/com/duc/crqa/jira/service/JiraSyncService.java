package com.duc.crqa.jira.service;

import com.duc.crqa.common.enums.CrStatus;
import com.duc.crqa.common.enums.Role;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.cr.service.ChangeRequestService;
import com.duc.crqa.jira.client.JiraClient;
import com.duc.crqa.jira.client.JiraConnection;
import com.duc.crqa.jira.dto.JiraIssue;
import com.duc.crqa.jira.dto.JiraSyncResult;
import com.duc.crqa.jira.entity.JiraConfig;
import com.duc.crqa.jira.entity.JiraCrSyncState;
import com.duc.crqa.jira.entity.JiraSyncRun;
import com.duc.crqa.jira.exception.JiraException;
import com.duc.crqa.jira.repository.JiraCrSyncStateRepository;
import com.duc.crqa.jira.repository.JiraSyncRunRepository;
import com.duc.crqa.notification.service.NotificationService;
import com.duc.crqa.security.CurrentUserService;
import com.duc.crqa.security.CustomUserDetails;
import com.duc.crqa.user.entity.User;
import com.duc.crqa.user.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Keeps change requests in step with JIRA, either on a schedule ({@code app.jira.sync-cron}, switched on with "Sync
 * automatically" on Administration -> JIRA Configuration) or on demand: "Sync from JIRA" on the Change Request list
 * and "Refresh from JIRA" on a change request's page (that one only, no import).
 *
 * <p>A run has two phases:
 * <ol>
 *   <li><strong>Refresh</strong> — every change request whose status is not {@link #CLOSED_CR_STATUSES closed} and that
 *   has a story number is refreshed from its JIRA issue. Issues are fetched with {@code key in (...)} in batches; when
 *   a batch fails (JIRA rejects the whole JQL if one key no longer exists) or misses keys, those keys are retried one
 *   by one. Each change request is updated in its own transaction through {@link ChangeRequestService#syncFromJira},
 *   which only writes and notifies when JIRA holds different values.</li>
 *   <li><strong>Import</strong> (when "Also import open JIRA stories" is on) — the import JQL
 *   ({@code sync_import_jql}, by default the import form's status options) is searched, and every story whose key is
 *   not yet on any change request — in any status, so a story whose change request is already completed is never
 *   imported again — is imported exactly as the manual import would (new change request, default test cycle and test
 *   case, or the existing Epic + Name change request linked to it).</li>
 * </ol>
 *
 * <p>The change request's status is never changed: when its JIRA issue reaches a closed status
 * ({@code app.jira.sync-closed-statuses}) it is flagged "Closed in JIRA" and its QA Lead and SA Lead are told once.
 *
 * <p>The scheduled run has no logged-in user, but creating a change request (and its default test cycle and case)
 * needs one, so it runs as the ADMIN who last saved the JIRA configuration, falling back to the first active ADMIN.
 * Only one run happens at a time (per application instance).
 */
@Service
public class JiraSyncService {

    private static final Logger log = LoggerFactory.getLogger(JiraSyncService.class);

    /** Change requests in these statuses are finished here and are no longer refreshed. */
    public static final List<CrStatus> CLOSED_CR_STATUSES = List.of(CrStatus.COMPLETED, CrStatus.CANCELLED);

    /** The audit user recorded for the sync's own entries in a scheduled run. */
    public static final String SCHEDULER_ACTOR = "jira-sync";

    private static final Pattern ISSUE_KEY = Pattern.compile("[A-Z][A-Z0-9_]*-\\d+");
    private static final int MAX_MESSAGE = 4000;
    private static final int MAX_ERROR = 1000;

    private final JiraClient jiraClient;
    private final JiraConfigService jiraConfigService;
    private final JiraImportService jiraImportService;
    private final ChangeRequestService changeRequestService;
    private final ChangeRequestRepository changeRequestRepository;
    private final JiraCrSyncStateRepository syncStateRepository;
    private final JiraSyncRunRepository syncRunRepository;
    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;

    private final AtomicBoolean running = new AtomicBoolean(false);

    public JiraSyncService(JiraClient jiraClient,
                           JiraConfigService jiraConfigService,
                           JiraImportService jiraImportService,
                           ChangeRequestService changeRequestService,
                           ChangeRequestRepository changeRequestRepository,
                           JiraCrSyncStateRepository syncStateRepository,
                           JiraSyncRunRepository syncRunRepository,
                           NotificationService notificationService,
                           CurrentUserService currentUserService,
                           UserRepository userRepository) {
        this.jiraClient = jiraClient;
        this.jiraConfigService = jiraConfigService;
        this.jiraImportService = jiraImportService;
        this.changeRequestService = changeRequestService;
        this.changeRequestRepository = changeRequestRepository;
        this.syncStateRepository = syncStateRepository;
        this.syncRunRepository = syncRunRepository;
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
    }

    // ------------------------------------------------------------------------------------------------ entry points

    /** The scheduled sync. The cron is fixed at start-up; the switches are read on every run. */
    @Scheduled(cron = "${app.jira.sync-cron:0 0 */2 * * *}")
    public void scheduledSync() {
        if (!jiraConfigService.isAutoSyncEnabled()) {
            log.debug("JIRA auto-sync is switched off");
            return;
        }
        if (!jiraConfigService.isServerSyncAvailable()) {
            log.warn("JIRA auto-sync is on but cannot run: the integration is disabled, not configured, or set to "
                    + "connect from the user's browser (the server has no route to JIRA in that mode)");
            return;
        }
        if (running.get()) {
            log.info("JIRA auto-sync skipped: another sync is still running");
            return;
        }
        User runAs = resolveRunAsUser();
        boolean importNew = jiraConfigService.isSyncImportEnabled();
        if (importNew && runAs == null) {
            log.warn("JIRA auto-sync cannot import new stories: there is no active ADMIN user to create the change "
                    + "requests as. Only existing change requests are refreshed.");
            importNew = false;
        }
        SecurityContext previous = SecurityContextHolder.getContext();
        try {
            if (runAs != null) {
                CustomUserDetails details = new CustomUserDetails(runAs);
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(details, null,
                        details.getAuthorities()));
                SecurityContextHolder.setContext(context);
            }
            JiraSyncResult result = run(JiraSyncRun.TRIGGER_SCHEDULED, SCHEDULER_ACTOR,
                    changeRequestRepository.findJiraSyncCandidates(CLOSED_CR_STATUSES), importNew);
            log.info("JIRA auto-sync finished: {}", result.summary());
        } catch (JiraException ex) {
            log.warn("JIRA auto-sync did not run: {}", ex.getMessage());
        } catch (RuntimeException ex) {
            // Never let an exception escape into the scheduler thread.
            log.error("JIRA auto-sync failed", ex);
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    /**
     * "Sync from JIRA" on the Change Request list: refreshes every change request that is not closed yet and, when
     * switched on, imports the open JIRA stories that have no change request yet.
     */
    public JiraSyncResult syncOpenChangeRequests() {
        ensureServerSyncAvailable();
        return run(JiraSyncRun.TRIGGER_MANUAL, manualActor(),
                changeRequestRepository.findJiraSyncCandidates(CLOSED_CR_STATUSES),
                jiraConfigService.isSyncImportEnabled());
    }

    /** "Refresh from JIRA" on a change request's page: that change request only (even when it is closed). */
    public JiraSyncResult syncChangeRequest(Long crId) {
        ensureServerSyncAvailable();
        ChangeRequest cr = changeRequestService.getById(crId);
        if (normalizeKey(cr.getStoryNumber()) == null) {
            throw new JiraException("This change request has no story number, so there is no JIRA issue to sync "
                    + "it from. Add the story number (the JIRA issue key) first.");
        }
        return run(JiraSyncRun.TRIGGER_MANUAL, manualActor(), List.of(cr), false);
    }

    // ------------------------------------------------------------------------------------------------ read side

    /** The most recent run, for the CR list and the JIRA Configuration screen ({@code @jiraSyncService.lastRun()}). */
    public JiraSyncRun lastRun() {
        return syncRunRepository.findFirstByOrderByStartedAtDesc().orElse(null);
    }

    /** The sync state of one change request, or {@code null} when it was never synced. */
    public JiraCrSyncState stateFor(Long crId) {
        return crId == null ? null : syncStateRepository.findById(crId).orElse(null);
    }

    /** The JIRA status of each listed change request (CR id to status), for the CR list's JIRA Status column. */
    public Map<Long, String> jiraStatuses(java.util.Collection<ChangeRequest> changeRequests) {
        Map<Long, String> statuses = new java.util.HashMap<>();
        if (changeRequests == null || changeRequests.isEmpty()) {
            return statuses;
        }
        List<Long> ids = changeRequests.stream().map(ChangeRequest::getId).filter(java.util.Objects::nonNull).toList();
        for (JiraCrSyncState state : syncStateRepository.findByCrIdIn(ids)) {
            if (state.getJiraStatus() != null) {
                statuses.put(state.getCrId(), state.getJiraStatus());
            }
        }
        return statuses;
    }

    /** The JIRA sync state of each listed change request (CR id to state), for the CR list's JIRA columns. */
    public Map<Long, JiraCrSyncState> statesFor(java.util.Collection<ChangeRequest> changeRequests) {
        Map<Long, JiraCrSyncState> states = new java.util.HashMap<>();
        if (changeRequests == null || changeRequests.isEmpty()) {
            return states;
        }
        List<Long> ids = changeRequests.stream().map(ChangeRequest::getId).filter(java.util.Objects::nonNull).toList();
        for (JiraCrSyncState state : syncStateRepository.findByCrIdIn(ids)) {
            states.put(state.getCrId(), state);
        }
        return states;
    }

    /** The JIRA statuses change requests currently have, for the CR list's JIRA Status filter. */
    public List<String> knownJiraStatuses() {
        return syncStateRepository.findDistinctJiraStatuses();
    }

    /** True when the manual sync buttons can work (server-side mode, enabled and configured). */
    public boolean isAvailable() {
        return jiraConfigService.isServerSyncAvailable();
    }

    /** True when "Sync from JIRA" also imports open stories (used for the button's confirmation text). */
    public boolean isImportEnabled() {
        return jiraConfigService.isSyncImportEnabled();
    }

    public boolean isRunning() {
        return running.get();
    }

    // ------------------------------------------------------------------------------------------------ the run

    private JiraSyncResult run(String trigger, String actor, List<ChangeRequest> candidates, boolean importNew) {
        if (!running.compareAndSet(false, true)) {
            throw new JiraException("A JIRA sync is already running. Wait for it to finish and try again.");
        }
        JiraSyncRun runRow = startRun(trigger, actor);
        Counters counters = new Counters();
        try {
            JiraConfig config = jiraConfigService.current();
            JiraConnection connection = new JiraConnection(config.getBaseUrl(), config.getEmail(),
                    config.getApiToken(), config.getCaCertificate(), jiraConfigService.timeoutSeconds());
            List<String> fields = jiraImportService.requestFields();
            Set<String> closedStatuses = jiraConfigService.syncClosedStatuses();

            refreshExisting(connection, fields, closedStatuses, candidates, actor, counters);
            if (importNew) {
                importOpenStories(connection, fields, closedStatuses, counters);
            }
            finishRun(runRow, counters, null);
        } catch (RuntimeException ex) {
            log.warn("JIRA sync aborted: {}", ex.getMessage());
            finishRun(runRow, counters, ex.getMessage());
            throw ex instanceof JiraException jira ? jira : new JiraException("JIRA sync failed: " + ex.getMessage(), ex);
        } finally {
            running.set(false);
        }
        return counters.toResult();
    }

    // ---------------------------------------------------------------------------------------- phase 1: refresh

    private void refreshExisting(JiraConnection connection, List<String> fields, Set<String> closedStatuses,
                                 List<ChangeRequest> candidates, String actor, Counters counters) {
        // Group by issue key: several change requests can point at the same story.
        Map<String, List<ChangeRequest>> byKey = new LinkedHashMap<>();
        for (ChangeRequest cr : candidates) {
            String key = normalizeKey(cr.getStoryNumber());
            if (key == null) {
                continue;   // a blank story number: nothing to sync from (filtered here, not in JPQL, for Oracle)
            }
            if (!ISSUE_KEY.matcher(key).matches()) {
                counters.checked++;
                fail(cr, counters, "story number \"" + cr.getStoryNumber() + "\" is not a JIRA issue key");
                continue;
            }
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(cr);
        }

        List<String> keys = new ArrayList<>(byKey.keySet());
        int batchSize = jiraConfigService.syncBatchSize();
        for (int from = 0; from < keys.size(); from += batchSize) {
            List<String> batch = keys.subList(from, Math.min(keys.size(), from + batchSize));
            Map<String, String> lookupErrors = new LinkedHashMap<>();
            Map<String, JiraIssue> found = fetchBatch(connection, fields, batch, lookupErrors);
            for (String key : batch) {
                JiraIssue issue = found.get(key);
                for (ChangeRequest cr : byKey.get(key)) {
                    counters.checked++;
                    if (issue == null) {
                        notFound(cr, key, counters, lookupErrors.get(key));
                    } else {
                        refresh(cr, key, issue, actor, closedStatuses, counters);
                    }
                }
            }
        }
    }

    /**
     * Fetches one batch of keys. JIRA answers the whole {@code key in (...)} search with an error when any key no
     * longer exists (deleted, or not visible to the API user), and an issue moved to another project comes back under
     * its new key; in both cases the affected keys are looked up one by one.
     */
    private Map<String, JiraIssue> fetchBatch(JiraConnection connection, List<String> fields, List<String> batch,
                                              Map<String, String> lookupErrors) {
        Map<String, JiraIssue> found = new LinkedHashMap<>();
        List<String> retry = new ArrayList<>();
        try {
            for (JiraIssue issue : jiraClient.search(connection, keyJql(batch), fields, batch.size())) {
                found.put(normalizeKey(issue.key()), issue);
            }
            for (String key : batch) {
                if (!found.containsKey(key)) {
                    retry.add(key);
                }
            }
        } catch (JiraException ex) {
            if (batch.size() == 1) {
                lookupErrors.put(batch.get(0), ex.getMessage());
                return found;
            }
            log.info("JIRA sync batch of {} key(s) failed ({}); retrying them one by one", batch.size(),
                    ex.getMessage());
            retry.addAll(batch);
        }
        for (String key : retry) {
            try {
                List<JiraIssue> single = jiraClient.search(connection, keyJql(List.of(key)), fields, 1);
                if (!single.isEmpty()) {
                    // Queried by its old key, a moved issue is returned under its new one: keep it under the old key.
                    found.put(key, single.get(0));
                }
            } catch (JiraException ex) {
                lookupErrors.put(key, ex.getMessage());
            }
        }
        return found;
    }

    private void refresh(ChangeRequest cr, String key, JiraIssue issue, String actor, Set<String> closedStatuses,
                         Counters counters) {
        try {
            List<String> changes = changeRequestService.syncFromJira(cr.getId(),
                    jiraImportService.toMapping(issue), actor);
            recordState(cr.getId(), issue, closedStatuses, !changes.isEmpty());
            if (changes.isEmpty()) {
                counters.unchanged++;
            } else {
                counters.updated++;
                log.info("JIRA sync updated {} ({}): {}", cr.getCrNumber(), key, String.join(", ", changes));
            }
        } catch (RuntimeException ex) {
            fail(cr, counters, key + ": " + ex.getMessage());
            log.warn("JIRA sync failed for {} ({}): {}", cr.getCrNumber(), key, ex.getMessage());
        }
    }

    // ----------------------------------------------------------------------------------------- phase 2: import

    /**
     * Searches the import JQL and imports every story whose key is not on any change request yet. The manual import's
     * code does the work, so a new story becomes the same change request (default project, environment SIT, default
     * test cycle and test case) and a story matching an existing Epic + Name change request is linked to it instead.
     */
    private void importOpenStories(JiraConnection connection, List<String> fields, Set<String> closedStatuses,
                                   Counters counters) {
        String jql = jiraConfigService.syncImportJql();
        List<JiraIssue> issues;
        try {
            issues = jiraClient.search(connection, jql, fields, jiraConfigService.syncImportMaxResults());
        } catch (JiraException ex) {
            counters.failed++;
            counters.errors.add("Import of open JIRA stories failed: " + ex.getMessage());
            log.warn("JIRA sync import search failed for jql={}: {}", jql, ex.getMessage());
            return;
        }
        if (issues.size() >= jiraConfigService.syncImportMaxResults()) {
            counters.errors.add("Import looked at the first " + issues.size() + " open stories only "
                    + "(app.jira.sync-import-max-results); the next sync continues with the rest.");
        }

        Set<String> known = new HashSet<>(changeRequestRepository.findAllStoryNumbersUpper());
        for (JiraIssue issue : issues) {
            String key = normalizeKey(issue.key());
            if (key == null || !known.add(key)) {
                continue;   // already a change request (in any status), or refreshed above
            }
            try {
                boolean created = changeRequestService.importFromJira(jiraImportService.toMapping(issue));
                if (created) {
                    counters.created++;
                    log.info("JIRA sync imported {} as a new change request", key);
                } else {
                    counters.updated++;   // an existing Epic + Name change request was linked to this story
                    log.info("JIRA sync linked {} to an existing change request", key);
                }
                changeRequestRepository.findFirstByStoryNumberIgnoreCaseOrderByIdDesc(key)
                        .ifPresent(cr -> recordState(cr.getId(), issue, closedStatuses, true));
            } catch (RuntimeException ex) {
                counters.failed++;
                counters.errors.add(key + " (import) — " + ex.getMessage());
                log.warn("JIRA sync could not import {}: {}", key, ex.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** Stores the issue's JIRA status on the change request's sync state and announces a newly closed issue once. */
    private void recordState(Long crId, JiraIssue issue, Set<String> closedStatuses, boolean changed) {
        JiraCrSyncState state = syncStateRepository.findById(crId).orElseGet(() -> new JiraCrSyncState(crId));
        boolean wasClosed = state.isClosedInJira();
        boolean closed = issue.status() != null
                && closedStatuses.contains(issue.status().trim().toLowerCase(Locale.ROOT));
        LocalDateTime now = LocalDateTime.now();
        state.setJiraKey(normalizeKey(issue.key()));
        state.setJiraStatus(issue.status());
        state.setRfbtDate(JiraImportService.rfbtDate(issue));
        state.setClosedInJira(closed);
        state.setLastSyncedAt(now);
        state.setSyncError(null);
        if (changed) {
            state.setLastChangedAt(now);
        }
        syncStateRepository.save(state);
        if (closed && !wasClosed) {
            notificationService.notifyCrClosedInJira(changeRequestService.getById(crId), issue.status());
        }
    }

    private void notFound(ChangeRequest cr, String key, Counters counters, String jiraError) {
        counters.notFound++;
        String message = key + " was not found in JIRA (deleted, moved without a redirect, or not visible to the "
                + "API user)" + (jiraError == null ? "" : ": " + jiraError);
        counters.errors.add(cr.getCrNumber() + " — " + message);
        recordError(cr, message);
    }

    private void fail(ChangeRequest cr, Counters counters, String message) {
        counters.failed++;
        counters.errors.add(cr.getCrNumber() + " — " + message);
        recordError(cr, message);
    }

    private void recordError(ChangeRequest cr, String message) {
        try {
            JiraCrSyncState state = syncStateRepository.findById(cr.getId())
                    .orElseGet(() -> new JiraCrSyncState(cr.getId()));
            state.setLastSyncedAt(LocalDateTime.now());
            state.setSyncError(truncate(message, MAX_ERROR));
            syncStateRepository.save(state);
        } catch (RuntimeException ex) {
            log.warn("Could not record the JIRA sync error of {}: {}", cr.getCrNumber(), ex.getMessage());
        }
    }

    /** The ADMIN who last saved the JIRA configuration, else the first active ADMIN; {@code null} when there is none. */
    private User resolveRunAsUser() {
        Long configuredBy = jiraConfigService.current().getUpdatedBy();
        if (configuredBy != null) {
            User user = userRepository.findById(configuredBy).orElse(null);
            if (user != null && user.isActive() && user.hasRole(Role.ADMIN)) {
                return user;
            }
        }
        return userRepository.findByRolesContainingAndActiveTrue(Role.ADMIN).stream().findFirst().orElse(null);
    }

    private JiraSyncRun startRun(String trigger, String actor) {
        JiraSyncRun run = new JiraSyncRun();
        run.setTriggerType(trigger);
        run.setTriggeredBy(actor);
        run.setStartedAt(LocalDateTime.now());
        run.setOutcome(JiraSyncRun.OUTCOME_RUNNING);
        return syncRunRepository.save(run);
    }

    private void finishRun(JiraSyncRun run, Counters counters, String abortMessage) {
        try {
            run.setFinishedAt(LocalDateTime.now());
            run.setCreatedCount(counters.created);
            run.setCheckedCount(counters.checked);
            run.setUpdatedCount(counters.updated);
            run.setUnchangedCount(counters.unchanged);
            run.setNotFoundCount(counters.notFound);
            run.setFailedCount(counters.failed);
            if (abortMessage != null) {
                run.setOutcome(JiraSyncRun.OUTCOME_FAILED);
                run.setMessage(truncate(abortMessage, MAX_MESSAGE));
            } else {
                run.setOutcome(counters.failed + counters.notFound > 0
                        ? JiraSyncRun.OUTCOME_PARTIAL : JiraSyncRun.OUTCOME_SUCCESS);
                run.setMessage(counters.errors.isEmpty() ? null
                        : truncate(String.join("\n", counters.errors), MAX_MESSAGE));
            }
            syncRunRepository.save(run);
        } catch (RuntimeException ex) {
            log.warn("Could not record the JIRA sync run: {}", ex.getMessage());
        }
    }

    private void ensureServerSyncAvailable() {
        if (!jiraConfigService.isEnabled()) {
            throw new JiraException("The JIRA integration is switched off. An ADMIN can enable it under "
                    + "Administration -> JIRA Configuration.");
        }
        if (!jiraConfigService.isConfigured()) {
            throw new JiraException("JIRA is not configured. An ADMIN must set the API URL, email and API token "
                    + "under Administration -> JIRA Configuration.");
        }
        if (jiraConfigService.isClientSide()) {
            throw new JiraException("JIRA is set to be reached from the user's browser, so this server cannot sync "
                    + "from it. Untick \"Connect to JIRA from the user's browser\" (for example after giving the "
                    + "server a proxy route to JIRA) to use the sync.");
        }
    }

    private String manualActor() {
        String username = currentUserService.currentUsername();
        return username == null ? SCHEDULER_ACTOR : username;
    }

    private static String keyJql(List<String> keys) {
        return "key in (" + String.join(",", keys) + ")";
    }

    private static String normalizeKey(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().toUpperCase(Locale.ROOT);
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private static final class Counters {
        int created;
        int checked;
        int updated;
        int unchanged;
        int notFound;
        int failed;
        final List<String> errors = new ArrayList<>();

        JiraSyncResult toResult() {
            return new JiraSyncResult(created, checked, updated, unchanged, notFound, failed, List.copyOf(errors));
        }
    }
}
