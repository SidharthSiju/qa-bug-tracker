package com.duc.crqa.cr.service;

import com.duc.crqa.audit.service.AuditService;
import com.duc.crqa.common.archive.service.ArchiveService;
import com.duc.crqa.common.enums.CrStatus;
import com.duc.crqa.common.exception.ConcurrencyException;
import com.duc.crqa.common.exception.ResourceNotFoundException;
import com.duc.crqa.common.enums.Complexity;
import com.duc.crqa.common.enums.CrPriority;
import com.duc.crqa.common.util.NumberGeneratorService;
import com.duc.crqa.config.DefaultTestCaseProperties;
import com.duc.crqa.config.JiraProperties;
import com.duc.crqa.cr.dto.CrForm;
import com.duc.crqa.cr.dto.CrSearchCriteria;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.entity.CrActivity;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.cr.repository.CrActivityRepository;
import com.duc.crqa.jira.dto.JiraCrMapping;
import com.duc.crqa.notification.service.NotificationService;
import com.duc.crqa.project.entity.Project;
import com.duc.crqa.project.repository.ProjectRepository;
import com.duc.crqa.project.service.ProjectService;
import com.duc.crqa.security.CurrentUserService;
import com.duc.crqa.testcase.dto.TestCaseForm;
import com.duc.crqa.testcase.service.TestCaseService;
import com.duc.crqa.testcycle.dto.TestCycleForm;
import com.duc.crqa.testcycle.entity.TestCycle;
import com.duc.crqa.testcycle.service.TestCycleService;
import com.duc.crqa.user.entity.User;
import com.duc.crqa.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;

import java.lang.System.Logger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeRequestService {

    /** Environment applied to change requests imported from JIRA. */
    public static final String JIRA_DEFAULT_ENVIRONMENT = "SIT";

    private final ChangeRequestRepository changeRequestRepository;
    private final CrActivityRepository crActivityRepository;
    private final ProjectRepository projectRepository;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final NumberGeneratorService numberGeneratorService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final TestCaseService testCaseService;
    private final TestCycleService testCycleService;
    private final DefaultTestCaseProperties defaultTestCaseProperties;
    private final ArchiveService archiveService;
    private final NotificationService notificationService;
    private final JiraProperties jiraProperties;

    public ChangeRequestService(ChangeRequestRepository changeRequestRepository,
                                CrActivityRepository crActivityRepository,
                                ProjectRepository projectRepository,
                                ProjectService projectService,
                                UserRepository userRepository,
                                NumberGeneratorService numberGeneratorService,
                                CurrentUserService currentUserService,
                                AuditService auditService,
                                TestCaseService testCaseService,
                                TestCycleService testCycleService,
                                DefaultTestCaseProperties defaultTestCaseProperties,
                                ArchiveService archiveService,
                                NotificationService notificationService,
                                JiraProperties jiraProperties) {
        this.changeRequestRepository = changeRequestRepository;
        this.crActivityRepository = crActivityRepository;
        this.projectRepository = projectRepository;
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.numberGeneratorService = numberGeneratorService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.testCaseService = testCaseService;
        this.testCycleService = testCycleService;
        this.defaultTestCaseProperties = defaultTestCaseProperties;
        this.archiveService = archiveService;
        this.notificationService = notificationService;
        this.jiraProperties = jiraProperties;
    }

    @Transactional(readOnly = true)
    public Page<ChangeRequest> search(CrSearchCriteria criteria, Pageable pageable) {
        return changeRequestRepository.findAll(buildSpecification(criteria), pageable);
    }

    @Transactional(readOnly = true)
    public List<ChangeRequest> findAll() {
        return changeRequestRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public ChangeRequest getById(Long id) {
        return changeRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found: " + id));
    }

    private static CrPriority mapPriority(String jira) {
        if (jira == null) return CrPriority.MEDIUM;
        return switch (jira.trim().toUpperCase()) {
            case "P1", "HIGHEST", "BLOCKER", "CRITICAL", "HIGH" -> CrPriority.HIGH;
            case "P3", "P4", "LOW", "LOWEST" -> CrPriority.LOW;
            default -> CrPriority.MEDIUM;
        };
    }

    /**
     * The people offered by the CR list's QA filter: users with a QA role plus anyone who is the QA of a change request
     * (a QA taken from JIRA need not have a QA role), sorted by name.
     */
    @Transactional(readOnly = true)
    public List<User> qaFilterUsers(List<User> qaRoleUsers) {
        java.util.Map<Long, User> users = new java.util.LinkedHashMap<>();
        if (qaRoleUsers != null) {
            qaRoleUsers.forEach(u -> users.putIfAbsent(u.getId(), u));
        }
        changeRequestRepository.findDistinctQaUsers().forEach(u -> users.putIfAbsent(u.getId(), u));
        return users.values().stream()
                .sorted(java.util.Comparator.comparing(User::displayLabel, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** The configured default QA Lead's name ({@code app.jira.default-qa-lead}), or {@code null} when blank. */
    public String defaultQaLeadName() {
        return trimToNull(jiraProperties.getDefaultQaLead());
    }

    /**
     * Makes the default QA Lead ({@code app.jira.default-qa-lead}) the QA Lead of every change request. Change requests
     * that already have that QA Lead are left alone; each one changed gets an activity entry and an audit record.
     *
     * @return how many change requests were changed
     */
    @Transactional
    public int assignDefaultQaLeadToAll() {
        String name = defaultQaLeadName();
        if (name == null) {
            throw new IllegalArgumentException("No default QA Lead is configured (app.jira.default-qa-lead)");
        }
        User qaLead = defaultQaLead();
        if (qaLead == null) {
            throw new IllegalArgumentException("No user has the display name \"" + name + "\" (the default QA Lead)");
        }
        Long actor = currentUserService.currentUserId();
        int changed = 0;
        for (ChangeRequest cr : changeRequestRepository.findAll()) {
            if (sameUser(qaLead, cr.getQaLead())) {
                continue;
            }
            String previous = cr.getQaLead() == null ? "none" : cr.getQaLead().displayLabel();
            cr.setQaLead(qaLead);
            cr.setUpdatedBy(actor);
            changeRequestRepository.save(cr);
            addActivity(cr, "QA_LEAD_CHANGED", "QA Lead set to the default " + qaLead.displayLabel()
                    + " (was " + previous + ")");
            auditService.record("CR_DEFAULT_QA_LEAD", "CHANGE_REQUEST", cr.getId(), previous, qaLead.displayLabel());
            changed++;
        }
        return changed;
    }

    /** The user named by {@code app.jira.default-qa-lead}, or {@code null} when unset or no such user exists. */
    private User defaultQaLead() {
        String name = trimToNull(jiraProperties.getDefaultQaLead());
        if (name == null) {
            return null;
        }
        User user = userByName(name);
        if (user == null) {
            org.slf4j.LoggerFactory.getLogger(ChangeRequestService.class).warn(
                    "Default QA Lead \"{}\" (app.jira.default-qa-lead) matches no user's display name", name);
        }
        return user;
    }

    /** The user whose display name matches a JIRA name, or {@code null}. */
    private User userByName(String name) {
        Long id = userIdByName(name);
        return id == null ? null : resolveUser(id);
    }

    private static boolean sameUser(User a, User b) {
        return b != null && a.getId() != null && a.getId().equals(b.getId());
    }

    private Long userIdByName(String name) {
        String n = trimToNull(name);
        return n == null ? null : userRepository.findFirstByDisplayNameIgnoreCase(n).map(User::getId).orElse(null);
    }
    
    @Transactional
    public ChangeRequest create(CrForm form) {
        ChangeRequest cr = new ChangeRequest();
        cr.setCrNumber(resolveCrNumber(form));
        applyForm(cr, form);
        cr.setStatus(CrStatus.CREATED);
        cr.setCreatedBy(currentUserService.currentUserId());
        cr.setUpdatedBy(currentUserService.currentUserId());

        ChangeRequest saved = changeRequestRepository.save(cr);
        addActivity(saved, "CREATED", "Change request created");
        if (defaultTestCaseProperties.isEnabled()) {
            TestCycle defaultCycle = createDefaultTestCycle(saved);
            createDefaultTestCase(saved, defaultCycle.getId());
        }
        auditService.record("CR_CREATED", "CHANGE_REQUEST", saved.getId(), null, saved.getCrNumber());
        return saved;
    }

    private TestCycle createDefaultTestCycle(ChangeRequest cr) {
        TestCycleForm form = new TestCycleForm();
        form.setCrId(cr.getId());
        form.setName("Default test cycle");
        return testCycleService.create(form);
    }

    private void createDefaultTestCase(ChangeRequest cr, Long cycleId) {
        TestCaseForm form = new TestCaseForm();
        form.setCrId(cr.getId());
        form.setCycleId(cycleId);
        form.setTitle("Default test case");
        form.setDescription("Auto-generated default test case for " + cr.getCrNumber());
        testCaseService.create(form);
    }

    private String resolveCrNumber(CrForm form) {
        String requested = form.getCrNumber();
        if (requested == null || requested.isBlank()) {
            return numberGeneratorService.nextCrNumber();
        }
        String crNumber = requested.trim();
        if (changeRequestRepository.existsByCrNumberAndCrName(crNumber, form.getCrName())) {
            throw new IllegalArgumentException("A change request with this Epic number and name already exists");
        }
        return crNumber;
    }

    @Transactional
    public ChangeRequest update(Long id, CrForm form) {
        ChangeRequest cr = getById(id);
        if (!cr.getVersion().equals(form.getVersion())) {
            throw new ConcurrencyException(
                    "This change request was modified by another user. Refresh the page and review the latest information before saving.");
        }
        String crNumber = form.getCrNumber() == null ? null : form.getCrNumber().trim();
        if (crNumber == null || crNumber.isBlank()) {
            throw new IllegalArgumentException("Epic number is required");
        }
        if (changeRequestRepository.existsByCrNumberAndCrNameAndIdNot(crNumber, form.getCrName(), id)) {
            throw new IllegalArgumentException("A change request with this Epic number and name already exists");
        }
        boolean crNumberChanged = !crNumber.equals(cr.getCrNumber());
        String oldValue = summarize(cr);
        cr.setCrNumber(crNumber);
        applyForm(cr, form);
        cr.setUpdatedBy(currentUserService.currentUserId());
        ChangeRequest saved = changeRequestRepository.save(cr);
        if (crNumberChanged) {
            // Test cases mirror the CR number in their epic link; keep them consistent with the new number.
            testCaseService.updateEpicLinkForCr(id, crNumber);
        }
        auditService.record("CR_UPDATED", "CHANGE_REQUEST", saved.getId(), oldValue, summarize(saved));
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        ChangeRequest cr = getById(id);
        // Move the CR and its whole subtree (cycles, test cases, bugs, activities) into the archive tables.
        archiveService.archiveAndDeleteChangeRequest(id);
        auditService.record("CHANGE_REQUEST_DELETED", "CHANGE_REQUEST", id, cr.getCrNumber(), null);
    }

    @Transactional
    public int deleteAll(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        List<ChangeRequest> changeRequests = changeRequestRepository.findAllById(ids);
        for (ChangeRequest cr : changeRequests) {
            archiveService.archiveAndDeleteChangeRequest(cr.getId());
            auditService.record("CHANGE_REQUEST_DELETED", "CHANGE_REQUEST", cr.getId(), cr.getCrNumber(), null);
        }
        return changeRequests.size();
    }

    @Transactional(readOnly = true)
    public Optional<ChangeRequest> findByCrNumberAndCrName(String crNumber, String crName) {
        return changeRequestRepository.findFirstByCrNumberAndCrName(crNumber, crName);
    }

    /**
     * Inserts or refreshes the change request described by a JIRA issue.
     *
     * <p>An existing change request is matched on (Epic number, name) and refreshed with the JIRA-owned values — story
     * number, description, DAC and HLD submit dates. Its project and environment are only filled in when they are still
     * empty, so values maintained in this application survive a re-import. The change request's QA Lead and SA Lead are
     * notified that an existing change request was updated from JIRA.
     *
     * @return {@code true} when a new change request was inserted, {@code false} when an existing one was refreshed
     */
    @Transactional
    public boolean importFromJira(JiraCrMapping mapping) {
        String crNumber = trimToNull(mapping.crNumber());
        if (crNumber == null) {
            throw new IllegalArgumentException("the JIRA issue has no epic number (parent key)");
        }
        String crName = trimToNull(mapping.crName());
        if (crName == null) {
            throw new IllegalArgumentException("the JIRA issue has no summary to use as the change request name");
        }
        String storyNumber = trimToNull(mapping.storyNumber());
        String description = trimToNull(mapping.description());

        Optional<ChangeRequest> existing = changeRequestRepository.findFirstByCrNumberAndCrName(crNumber, crName);
        if (existing.isPresent()) {
            ChangeRequest cr = existing.get();
            String oldValue = summarize(cr);

            cr.setStoryNumber(storyNumber);
            if (description != null) {
                cr.setDescription(description);
            }
            if (mapping.dacSubmitDate() != null) {
                cr.setDacSubmitDate(mapping.dacSubmitDate().atStartOfDay());
            }
            if (mapping.hldSubmitDate() != null) {
                cr.setHldSubmitDate(mapping.hldSubmitDate().atStartOfDay());
            }
            String importedSprint = sprintName(mapping.sprint());
            if (importedSprint != null) {
                cr.setSprintName(importedSprint);
            }
            if (cr.getProject() == null) {
                cr.setProject(projectService.getOrCreateDefaultProject());
            }
            if (cr.getEnvironment() == null || cr.getEnvironment().isBlank()) {
                cr.setEnvironment(JIRA_DEFAULT_ENVIRONMENT);
            }
            if (mapping.kickoffDate() != null) {
                cr.setPlannedStartDate(mapping.kickoffDate().atStartOfDay());
            }
            if (trimToNull(mapping.jiraPriority()) != null) {
                cr.setPriority(mapPriority(mapping.jiraPriority()));
            }
            User saLead = userByName(mapping.solutionArchitect());
            if (saLead != null) cr.setSaLead(saLead);
            User developer = userByName(mapping.developer());
            if (developer != null) cr.setDevelopmentOwner(developer);
            User qa = userByName(mapping.qa());
            if (qa != null) cr.setQa(qa);
            if (cr.getQaLead() == null) cr.setQaLead(defaultQaLead());
            cr.setUpdatedBy(currentUserService.currentUserId());

            ChangeRequest saved = changeRequestRepository.save(cr);
            addActivity(saved, "JIRA_IMPORT", "Updated from JIRA import (story " + storyNumber + ")");
            auditService.record("CR_UPDATED_FROM_JIRA", "CHANGE_REQUEST", saved.getId(), oldValue, summarize(saved));
            notificationService.notifyCrUpdatedFromJira(saved);
            return false;
        }

        CrForm form = new CrForm();
        form.setCrNumber(crNumber);
        form.setCrName(crName);
        form.setStoryNumber(storyNumber);
        form.setDescription(description);
        form.setEnvironment(JIRA_DEFAULT_ENVIRONMENT);
        form.setComplexity(Complexity.MEDIUM);
        form.setDacSubmitDate(mapping.dacSubmitDate());
        form.setHldSubmitDate(mapping.hldSubmitDate());
        form.setSprintName(sprintName(mapping.sprint()));
        form.setPriority(mapPriority(mapping.jiraPriority()));
        form.setPlannedStartDate(mapping.kickoffDate());
        form.setSaLeadId(userIdByName(mapping.solutionArchitect()));
        User defaultQaLead = defaultQaLead();
        form.setQaLeadId(defaultQaLead == null ? null : defaultQaLead.getId());
        form.setQaId(userIdByName(mapping.qa()));
        form.setDevelopmentOwnerId(userIdByName(mapping.developer()));
        // The project is left unset so the default project is used; every other field keeps its default value and can
        // be completed later from the change request screens.
        
        System.out.printf("JIRA import {%s}: priority={%s}, kickoff={%s}, sa={%s}, dev={%s}, qa={%s}",
                mapping.storyNumber(), mapping.jiraPriority(), mapping.kickoffDate(),
                mapping.solutionArchitect(), mapping.developer(), mapping.qa());
        ChangeRequest saved = create(form);
        auditService.record("CR_IMPORTED_FROM_JIRA", "CHANGE_REQUEST", saved.getId(), null, saved.getCrNumber());
        return true;
    }

    /**
     * Refreshes an existing change request from its JIRA issue (the JIRA sync, manual or scheduled).
     *
     * <p>The change request is identified by id (the sync matched it on its story number), so an issue whose summary
     * was edited in JIRA renames the change request instead of creating a duplicate as a name-matched import would.
     * Every JIRA value is compared with the change request and whatever differs is updated — name, story number (an
     * issue moved to another project gets a new key), description, DAC/HLD submit dates, sprint, planned start date
     * (kick-off date), priority, SA Lead, development owner and QA (JIRA's "QA Lead" field). A value that is empty in
     * JIRA (or an owner whose JIRA name matches no user here) leaves the change request's value as it is. The QA Lead
     * does not come from JIRA: a change request without one gets {@code app.jira.default-qa-lead}. Status, environment
     * and project are never touched.
     *
     * <p>Nothing is written, logged or notified when JIRA holds the same values, so a frequent sync stays quiet.
     *
     * @param actor the username recorded in the audit log (the scheduled job has no logged-in user)
     * @return the labels of the fields that changed; empty when the change request was already up to date
     */
    @Transactional
    public List<String> syncFromJira(Long crId, JiraCrMapping mapping, String actor) {
        ChangeRequest cr = getById(crId);
        String oldValue = summarize(cr);
        List<String> changes = new ArrayList<>();

        String crName = trimToNull(mapping.crName());
        if (crName != null && !crName.equals(cr.getCrName())) {
            if (changeRequestRepository.existsByCrNumberAndCrNameAndIdNot(cr.getCrNumber(), crName, crId)) {
                throw new IllegalArgumentException("JIRA renamed the story to \"" + crName + "\", but another change "
                        + "request with Epic number " + cr.getCrNumber() + " already has that name");
            }
            cr.setCrName(crName);
            changes.add("name");
        }
        String storyNumber = trimToNull(mapping.storyNumber());
        if (storyNumber != null && !storyNumber.equalsIgnoreCase(trimToNull(cr.getStoryNumber()))) {
            cr.setStoryNumber(storyNumber);
            changes.add("story number");
        }
        String description = trimToNull(mapping.description());
        if (description != null && !description.equals(cr.getDescription())) {
            cr.setDescription(description);
            changes.add("description");
        }
        if (mapping.dacSubmitDate() != null
                && !mapping.dacSubmitDate().atStartOfDay().equals(cr.getDacSubmitDate())) {
            cr.setDacSubmitDate(mapping.dacSubmitDate().atStartOfDay());
            changes.add("DAC submit date");
        }
        if (mapping.hldSubmitDate() != null
                && !mapping.hldSubmitDate().atStartOfDay().equals(cr.getHldSubmitDate())) {
            cr.setHldSubmitDate(mapping.hldSubmitDate().atStartOfDay());
            changes.add("HLD submit date");
        }
        String sprint = sprintName(mapping.sprint());
        if (sprint != null && !sprint.equals(cr.getSprintName())) {
            cr.setSprintName(sprint);
            changes.add("sprint (" + sprint + ")");
        }
        if (mapping.kickoffDate() != null
                && !mapping.kickoffDate().atStartOfDay().equals(cr.getPlannedStartDate())) {
            cr.setPlannedStartDate(mapping.kickoffDate().atStartOfDay());
            changes.add("planned start date");
        }
        if (trimToNull(mapping.jiraPriority()) != null) {
            CrPriority priority = mapPriority(mapping.jiraPriority());
            if (priority != cr.getPriority()) {
                cr.setPriority(priority);
                changes.add("priority (" + priority + ")");
            }
        }
        User saLead = userByName(mapping.solutionArchitect());
        if (saLead != null && !sameUser(saLead, cr.getSaLead())) {
            cr.setSaLead(saLead);
            changes.add("SA Lead");
        }
        User developer = userByName(mapping.developer());
        if (developer != null && !sameUser(developer, cr.getDevelopmentOwner())) {
            cr.setDevelopmentOwner(developer);
            changes.add("development owner");
        }
        User qa = userByName(mapping.qa());
        if (qa != null && !sameUser(qa, cr.getQa())) {
            cr.setQa(qa);
            changes.add("QA");
        }
        if (cr.getQaLead() == null) {
            User qaLead = defaultQaLead();
            if (qaLead != null) {
                cr.setQaLead(qaLead);
                changes.add("QA Lead");
            }
        }

        if (changes.isEmpty()) {
            return changes;
        }

        cr.setUpdatedBy(currentUserService.currentUserId());
        ChangeRequest saved = changeRequestRepository.save(cr);
        String changed = String.join(", ", changes);
        addActivity(saved, "JIRA_SYNC", "Synced from JIRA (story " + saved.getStoryNumber() + "): " + changed);
        auditService.record(actor, "CR_SYNCED_FROM_JIRA", "CHANGE_REQUEST", saved.getId(), oldValue,
                summarize(saved) + ", changed=" + changed);
        notificationService.notifyCrSyncedFromJira(saved, changed);
        return changes;
    }

    /**
     * The JIRA sprint as a Sprint Name (the column holds 100 characters). {@code null} — a story in the backlog, no
     * sprint — leaves the change request's Sprint Name as it is.
     */
    private static String sprintName(String jiraSprint) {
        String sprint = trimToNull(jiraSprint);
        return sprint == null || sprint.length() <= 100 ? sprint : sprint.substring(0, 100);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public void addActivity(ChangeRequest cr, String activityType, String description) {
        CrActivity activity = new CrActivity();
        activity.setCr(cr);
        activity.setActivityType(activityType);
        activity.setDescription(description);
        activity.setPerformedBy(currentUserService.currentUserId());
        crActivityRepository.save(activity);
    }

    @Transactional(readOnly = true)
    public List<CrActivity> activities(Long crId) {
        return crActivityRepository.findByCrIdOrderByPerformedAtDesc(crId);
    }

    @Transactional(readOnly = true)
    public Page<CrActivity> searchActivities(Long crId, String search, Pageable pageable) {
        return crActivityRepository.findAll(buildActivitySpecification(crId, search), pageable);
    }

    private Specification<CrActivity> buildActivitySpecification(Long crId, String search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("cr").get("id"), crId));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("activityType")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @Transactional(readOnly = true)
    public long countByStatus(CrStatus status) {
        return changeRequestRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public long countByStatusIn(List<CrStatus> statuses) {
        return changeRequestRepository.countByStatusIn(statuses);
    }

    private void applyForm(ChangeRequest cr, CrForm form) {
        cr.setCrName(form.getCrName());
        cr.setDescription(form.getDescription());
        cr.setEnvironment(form.getEnvironment());
        cr.setPriority(form.getPriority());
        cr.setComplexity(form.getComplexity());
        cr.setSprintName(form.getSprintName());
        cr.setStoryNumber(form.getStoryNumber());
        cr.setPlannedStartDate(form.getPlannedStartDate() == null ? null : form.getPlannedStartDate().atStartOfDay());
        cr.setPlannedEndDate(form.getPlannedEndDate() == null ? null : form.getPlannedEndDate().atStartOfDay());
        cr.setActualStartDate(form.getActualStartDate() == null ? null : form.getActualStartDate().atStartOfDay());
        cr.setActualEndDate(form.getActualEndDate() == null ? null : form.getActualEndDate().atStartOfDay());
        cr.setDacSubmitDate(form.getDacSubmitDate() == null ? null : form.getDacSubmitDate().atStartOfDay());
        cr.setHldSubmitDate(form.getHldSubmitDate() == null ? null : form.getHldSubmitDate().atStartOfDay());

        if (form.getProjectId() != null) {
            cr.setProject(projectRepository.findById(form.getProjectId()).orElse(null));
        } else {
            cr.setProject(projectService.getOrCreateDefaultProject());
        }
        if (form.getDevelopmentOwnerId() != null) {
            cr.setDevelopmentOwner(resolveUser(form.getDevelopmentOwnerId()));
        } else {
            cr.setDevelopmentOwner(null);
        }
        if (form.getQaLeadId() != null) {
            cr.setQaLead(resolveUser(form.getQaLeadId()));
        } else {
            cr.setQaLead(null);
        }
        if (form.getSaLeadId() != null) {
            cr.setSaLead(resolveUser(form.getSaLeadId()));
        } else {
            cr.setSaLead(null);
        }
        if (form.getQaId() != null) {
            cr.setQa(resolveUser(form.getQaId()));
        } else {
            cr.setQa(null);
        }
    }

    private User resolveUser(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    private Specification<ChangeRequest> buildSpecification(CrSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.getSearch() != null && !criteria.getSearch().isBlank()) {
                String like = "%" + criteria.getSearch().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("crNumber")), like),
                        cb.like(cb.lower(root.get("crName")), like)));
            }
            if (criteria.getProjectId() != null) {
                predicates.add(cb.equal(root.get("project").get("id"), criteria.getProjectId()));
            }
            if (criteria.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.getStatus()));
            }
            if (criteria.getPriority() != null) {
                predicates.add(cb.equal(root.get("priority"), criteria.getPriority()));
            }
            if (criteria.getComplexity() != null) {
                predicates.add(cb.equal(root.get("complexity"), criteria.getComplexity()));
            }
            if (criteria.getSprintName() != null && !criteria.getSprintName().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("sprintName")),
                        "%" + criteria.getSprintName().toLowerCase() + "%"));
            }
            if (criteria.getJiraStatus() != null && !criteria.getJiraStatus().isBlank()) {
                jakarta.persistence.criteria.Subquery<Long> synced = query.subquery(Long.class);
                jakarta.persistence.criteria.Root<com.duc.crqa.jira.entity.JiraCrSyncState> state =
                        synced.from(com.duc.crqa.jira.entity.JiraCrSyncState.class);
                synced.select(state.<Long>get("crId")).where(cb.equal(cb.lower(state.<String>get("jiraStatus")),
                        criteria.getJiraStatus().trim().toLowerCase(java.util.Locale.ROOT)));
                predicates.add(root.get("id").in(synced));
            }
            if (criteria.getQaId() != null) {
                predicates.add(cb.equal(root.get("qa").get("id"), criteria.getQaId()));
            }
            if (criteria.getQaLeadId() != null) {
                predicates.add(cb.equal(root.get("qaLead").get("id"), criteria.getQaLeadId()));
            }
            if (criteria.getDevelopmentOwnerId() != null) {
                predicates.add(cb.equal(root.get("developmentOwner").get("id"), criteria.getDevelopmentOwnerId()));
            }
            if (criteria.getSaLeadId() != null) {
                predicates.add(cb.equal(root.get("saLead").get("id"), criteria.getSaLeadId()));
            }
            if (criteria.getFromDate() != null && !criteria.getFromDate().isBlank()) {
                LocalDate from = LocalDate.parse(criteria.getFromDate());
                predicates.add(cb.greaterThanOrEqualTo(root.get("plannedEndDate"), from.atStartOfDay()));
            }
            if (criteria.getToDate() != null && !criteria.getToDate().isBlank()) {
                LocalDate to = LocalDate.parse(criteria.getToDate());
                predicates.add(cb.lessThanOrEqualTo(root.get("plannedEndDate"), to.atTime(23, 59, 59)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String summarize(ChangeRequest cr) {
        return "CR=" + cr.getCrNumber() + ", name=" + cr.getCrName() + ", status=" + cr.getStatus();
    }
}
