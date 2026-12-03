package com.duc.crqa.notification.controller;

import com.duc.crqa.bug.entity.Bug;
import com.duc.crqa.bug.repository.BugRepository;
import com.duc.crqa.common.exception.ResourceNotFoundException;
import com.duc.crqa.cr.entity.ChangeRequest;
import com.duc.crqa.cr.repository.ChangeRequestRepository;
import com.duc.crqa.notification.entity.Notification;
import com.duc.crqa.notification.repository.NotificationRepository;
import com.duc.crqa.security.CurrentUserService;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;
    private final ChangeRequestRepository changeRequestRepository;
    private final BugRepository bugRepository;

    public NotificationController(NotificationRepository notificationRepository,
                                  CurrentUserService currentUserService,
                                  ChangeRequestRepository changeRequestRepository,
                                  BugRepository bugRepository) {
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
        this.changeRequestRepository = changeRequestRepository;
        this.bugRepository = bugRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String list(Model model) {
        Long userId = currentUserService.currentUserId();
        List<Notification> notifications = userId == null ? List.of()
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", notifications.stream().filter(n -> !n.isReadFlag()).count());
        model.addAttribute("storyFor", storiesFor(notifications));
        return "notification/list";
    }

    @PostMapping("/{id}/read")
    @Transactional
    public String markRead(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Notification notification = notificationRepository.findById(id)
                .filter(n -> n.getRecipient() != null
                        && Objects.equals(n.getRecipient().getId(), currentUserService.currentUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + id));
        notification.setReadFlag(true);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
        redirectAttributes.addFlashAttribute("success", "Notification marked as read");
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    @Transactional
    public String markAllRead(RedirectAttributes redirectAttributes) {
        Long userId = currentUserService.currentUserId();
        int changed = userId == null ? 0 : notificationRepository.markAllRead(userId, LocalDateTime.now());
        redirectAttributes.addFlashAttribute("success", changed == 0 ? "No unread notifications"
                : changed + " notification(s) marked as read");
        return "redirect:/notifications";
    }

    @PostMapping("/delete-all")
    @Transactional
    public String deleteAll(RedirectAttributes redirectAttributes) {
        Long userId = currentUserService.currentUserId();
        int deleted = userId == null ? 0 : notificationRepository.deleteAllForRecipient(userId);
        redirectAttributes.addFlashAttribute("success", deleted == 0 ? "No notifications to delete"
                : deleted + " notification(s) deleted");
        return "redirect:/notifications";
    }

    /**
     * The change request (story) each notification is about: the referenced change request itself, or the change
     * request of the referenced bug. Notifications whose change request or bug no longer exists get no entry.
     */
    private Map<Long, ChangeRequest> storiesFor(List<Notification> notifications) {
        Set<Long> crIds = notifications.stream().filter(n -> "CR".equals(n.getReferenceType()))
                .map(Notification::getReferenceId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> bugIds = notifications.stream().filter(n -> "BUG".equals(n.getReferenceType()))
                .map(Notification::getReferenceId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ChangeRequest> crs = changeRequestRepository.findAllById(crIds).stream()
                .collect(Collectors.toMap(ChangeRequest::getId, cr -> cr));
        Map<Long, ChangeRequest> bugCrs = new HashMap<>();
        for (Bug bug : bugRepository.findAllById(bugIds)) {
            if (bug.getCr() != null) {
                bugCrs.put(bug.getId(), bug.getCr());
            }
        }
        Map<Long, ChangeRequest> result = new HashMap<>();
        for (Notification n : notifications) {
            ChangeRequest cr = "CR".equals(n.getReferenceType()) ? crs.get(n.getReferenceId())
                    : "BUG".equals(n.getReferenceType()) ? bugCrs.get(n.getReferenceId()) : null;
            if (cr != null) {
                result.put(n.getId(), cr);
            }
        }
        return result;
    }
}
