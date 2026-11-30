package com.duc.crqa.jira.controller;

import com.duc.crqa.jira.dto.JiraSyncResult;
import com.duc.crqa.jira.exception.JiraException;
import com.duc.crqa.jira.service.JiraSyncService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Manual JIRA sync: "Sync from JIRA" on the Change Request list refreshes every change request that is not closed
 * yet, and "Refresh from JIRA" on a change request's page refreshes that one. Same roles as the JIRA import.
 */
@Controller
@RequestMapping("/change-requests")
@PreAuthorize("hasAnyRole('ADMIN','CR_MANAGER','SA_LEAD','QA_LEAD')")
public class CrJiraSyncController {

    /** How many per-CR problems are listed in the flash message; the rest are in the run record. */
    private static final int MAX_ERRORS_SHOWN = 5;

    private final JiraSyncService jiraSyncService;

    public CrJiraSyncController(JiraSyncService jiraSyncService) {
        this.jiraSyncService = jiraSyncService;
    }

    @PostMapping("/jira-sync")
    public String syncOpen(RedirectAttributes redirectAttributes) {
        try {
            report(jiraSyncService.syncOpenChangeRequests(), "Open change requests synced from JIRA",
                    redirectAttributes);
        } catch (JiraException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/change-requests";
    }

    @PostMapping("/{id}/jira-sync")
    public String syncOne(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            JiraSyncResult result = jiraSyncService.syncChangeRequest(id);
            if (result.updated() > 0) {
                redirectAttributes.addFlashAttribute("success", "Change request refreshed from JIRA");
            } else if (result.unchanged() > 0) {
                redirectAttributes.addFlashAttribute("success", "Already up to date with JIRA");
            } else {
                redirectAttributes.addFlashAttribute("error", "Could not refresh from JIRA: "
                        + String.join("; ", result.errors()));
            }
        } catch (JiraException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/change-requests/" + id;
    }

    private static void report(JiraSyncResult result, String title, RedirectAttributes redirectAttributes) {
        if (result.checked() == 0 && result.created() == 0 && result.errors().isEmpty()) {
            redirectAttributes.addFlashAttribute("success",
                    "Nothing to sync: no open change requests with a story number, and no new open JIRA stories");
            return;
        }
        if (result.failed() + result.notFound() == 0) {
            redirectAttributes.addFlashAttribute("success", title + ": " + result.summary());
            return;
        }
        List<String> errors = result.errors();
        String shown = String.join("; ", errors.subList(0, Math.min(MAX_ERRORS_SHOWN, errors.size())));
        String more = errors.size() > MAX_ERRORS_SHOWN ? " (and " + (errors.size() - MAX_ERRORS_SHOWN) + " more)" : "";
        redirectAttributes.addFlashAttribute("warning", title + ": " + result.summary() + ". " + shown + more);
    }
}
