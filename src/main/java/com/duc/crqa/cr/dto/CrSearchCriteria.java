package com.duc.crqa.cr.dto;

import com.duc.crqa.common.enums.Complexity;
import com.duc.crqa.common.enums.CrPriority;
import com.duc.crqa.common.enums.CrStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CrSearchCriteria {

    private String search;

    private Long projectId;

    private CrStatus status;

    private CrPriority priority;

    private Complexity complexity;

    private String sprintName;

    /** JIRA status of the story (e.g. INITIATION), as last seen by the JIRA import/sync. */
    private String jiraStatus;

    private Long qaLeadId;

    /** The change request's QA (not its QA Lead). */
    private Long qaId;

    private Long saLeadId;

    private Long developmentOwnerId;

    private String fromDate;

    private String toDate;
}
