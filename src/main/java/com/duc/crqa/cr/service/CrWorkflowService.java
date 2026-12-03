package com.duc.crqa.cr.service;

import com.duc.crqa.audit.service.AuditService;
import com.duc.crqa.common.enums.CrStatus;
import com.duc.crqa.common.enums.Role;
import com.duc.crqa.common.exception.WorkflowException;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.notification.service.NotificationService;
import com.duc.crqa.security.CurrentUserService;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CrWorkflowService {

    /**
     * A change request's status can be set to any other status at any stage — there is no fixed order. Who may change
     * it is the same set of roles that may edit change requests.
     */

    private final ChangeRequestRepository changeRequestRepository;
    private final ChangeRequestService changeRequestService;
    private final CurrentUserService currentUserService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public CrWorkflowService(ChangeRequestRepository changeRequestRepository,
                             ChangeRequestService changeRequestService,
                             CurrentUserService currentUserService,
                             AuditService auditService,
                             NotificationService notificationService) {
        this.changeRequestRepository = changeRequestRepository;
        this.changeRequestService = changeRequestService;
        this.currentUserService = currentUserService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public void transition(Long crId, CrStatus target) {
        ChangeRequest cr = changeRequestService.getById(crId);
        CrStatus current = cr.getStatus();

        if (current == target) {
            throw new WorkflowException("Change request is already in status " + target);
        }
        authorize();

        cr.setStatus(target);
        if (target == CrStatus.QA_IN_PROGRESS && cr.getActualStartDate() == null) {
            cr.setActualStartDate(LocalDateTime.now());
        }
        if (target == CrStatus.COMPLETED && cr.getActualEndDate() == null) {
            cr.setActualEndDate(LocalDateTime.now());
        }
        cr.setUpdatedBy(currentUserService.currentUserId());

        changeRequestRepository.save(cr);
        changeRequestService.addActivity(cr, "STATUS_CHANGED", current + " -> " + target);
        auditService.record("CR_STATUS_CHANGED", "CHANGE_REQUEST", cr.getId(), current.name(), target.name());

        if (target == CrStatus.READY_FOR_QA) {
            notificationService.notifyCrReadyForQa(cr);
        } else if (target == CrStatus.COMPLETED) {
            notificationService.notifyCrCompleted(cr);
        }
    }

    private void authorize() {
        if (!(currentUserService.hasRole(Role.ADMIN) || currentUserService.hasRole(Role.CR_MANAGER)
                || currentUserService.hasRole(Role.SA_LEAD) || currentUserService.hasRole(Role.QA_LEAD))) {
            throw new WorkflowException("Only an Admin, CR Manager, SA Lead or QA Lead can change a change request's "
                    + "status");
        }
    }
}
