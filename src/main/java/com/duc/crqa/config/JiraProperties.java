package com.duc.crqa.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Defaults for the JIRA integration, bound to {@code app.jira.*} in application.yml. These seed the editable
 * {@code IT_jira_config} row the first time the JIRA Configuration screen is used; from then on the stored values
 * win (the ADMIN can change everything without a restart).
 */
@Component
@ConfigurationProperties(prefix = "app.jira")
@Getter
@Setter
public class JiraProperties {

    /** Whether the JIRA integration is switched on; when off the "Import from JIRA" button is not shown. */
    private boolean enabled = true;

    /**
     * Run the JIRA search in the user's browser instead of on the server. Needed when this server cannot reach JIRA
     * (no internet route) while the user's browser can. The browser must be allowed to call JIRA (CORS) - see the
     * JIRA Configuration screen.
     */
    private boolean clientSide = false;

    /** JIRA base URL, e.g. {@code https://jira.example.com}. May also be given as a full search endpoint. */
    private String baseUrl = "https://okducagile.atlassian.net/rest/api/3/search/jql";

    /** Account email used for JIRA basic authentication. */
    private String email = "";

    /** JIRA API token used for JIRA basic authentication. */
    private String apiToken = "";

    /**
     * PEM certificate (or chain) of the authority that signs the JIRA server's certificate, used when this JVM does
     * not already trust it — a private CA, or a reverse proxy such as nginx in front of JIRA. Blank uses the JVM's
     * default truststore.
     */
    private String caCertificate = "";

    /** Maximum number of issues to fetch from JIRA. */
    private int maxResults = 50;

    /** Request timeout in seconds for JIRA calls. */
    private int timeoutSeconds = 30;

    /**
     * JQL template. {@code {{status}}} and {@code {{createdFrom}}} are replaced with the values selected on the
     * import search form.
     */
    private String jql = "project = OKQABUG AND issuetype in (Story,Task,Bug) and status = {{status}} "
            + "AND created >= \"{{createdFrom}}\" ORDER BY created ASC";

    /** Comma-separated JIRA fields to request for every issue. */
    private String fields = "parent,summary,issuetype,status,priority,assignee,project,created,"
            + "customfield_10066,customfield_10037,customfield_10038,customfield_10033,customfield_10034,"
            + "customfield_10159,customfield_10146,customfield_10105,customfield_10150,customfield_10143";

    /** Comma-separated options offered by the "status" dropdown on the import search form. */
    private String statuses = "INITIATION,FEASIBILITY,DAC Build,HLD Build,HLG Approval,DEVELOPMENT,SIT,UAT";

    /**
     * Web page of a JIRA issue, used for the Epic Number and Story Number links. {@code {key}} is replaced with the
     * epic or story number, e.g. {@code https://okducagile.atlassian.net/browse/OKQABUG-23769}.
     */
    private String browseUrl = "https://okducagile.atlassian.net/browse/{key}";

    /**
     * Display name of the user made QA Lead of a change request created or synced from JIRA when it has no QA Lead
     * yet. Blank switches this off.
     */
    private String defaultQaLead = "SRI BHARATHI LAKSHMI ANDAL VANGALA";

    /** Seed value of the "Sync automatically" switch (editable at runtime on Administration -> JIRA Configuration). */
    private boolean autoSyncEnabled = false;

    /**
     * When the automatic sync runs (Spring 6-field cron). Read at start-up, so changing it needs a restart; the
     * on/off switch itself is read on every run.
     */
    private String syncCron = "0 0 */2 * * *";

    /** How many issue keys go into one {@code key in (...)} search. */
    private int syncBatchSize = 50;

    /**
     * JIRA statuses (case-insensitive, comma-separated) that mean the issue is finished in JIRA. A change request
     * whose issue reaches one is flagged "Closed in JIRA" and its QA Lead and SA Lead are told once; its status here
     * is never changed by the sync.
     */
    private String syncClosedStatuses = "Done,Closed,Cancelled,Canceled,Resolved,Rejected,Released";

    /** Seed value of "Also import open JIRA stories" (editable on Administration -> JIRA Configuration). */
    private boolean syncImportEnabled = true;

    /**
     * Seed JQL of the stories the sync imports when they have no change request yet. {@code {{statuses}}} becomes the
     * import form's status options (the open workflow statuses), quoted.
     */
    private String syncImportJql = "project = OKQABUG AND issuetype in (Story,Task,Bug) AND status in ({{statuses}}) "
            + "ORDER BY created ASC";

    /** Upper limit of stories one sync run looks at for import (fetched in pages of 100). */
    private int syncImportMaxResults = 500;
}
