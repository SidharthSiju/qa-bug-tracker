-- JIRA sync: automatic (scheduled) and manual refresh of change requests that are not closed yet.
-- Oracle version of db/postgresql/V29__jira_sync.sql. The per-CR sync state lives in its own table so the
-- "SELECT t.*" copy into IT_change_request_archive keeps working.

ALTER TABLE IT_jira_config ADD (auto_sync_enabled NUMBER(1) DEFAULT 0 NOT NULL);

CREATE TABLE IT_jira_cr_sync (
    cr_id              NUMBER(19,0) NOT NULL,
    jira_key           VARCHAR2(100),
    jira_status        VARCHAR2(100),
    closed_in_jira     NUMBER(1) DEFAULT 0 NOT NULL,
    last_synced_at     TIMESTAMP,
    last_changed_at    TIMESTAMP,
    sync_error         VARCHAR2(1000),
    CONSTRAINT pk_jira_cr_sync PRIMARY KEY (cr_id),
    CONSTRAINT fk_jira_cr_sync_cr FOREIGN KEY (cr_id) REFERENCES IT_change_request (id) ON DELETE CASCADE
);

CREATE SEQUENCE IT_JIRA_SYNC_RUN_SEQ START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;

CREATE TABLE IT_jira_sync_run (
    id               NUMBER(19,0) NOT NULL,
    trigger_type     VARCHAR2(20) NOT NULL,
    triggered_by     VARCHAR2(100),
    started_at       TIMESTAMP NOT NULL,
    finished_at      TIMESTAMP,
    outcome          VARCHAR2(20) NOT NULL,
    checked_count    NUMBER(10,0) DEFAULT 0 NOT NULL,
    updated_count    NUMBER(10,0) DEFAULT 0 NOT NULL,
    unchanged_count  NUMBER(10,0) DEFAULT 0 NOT NULL,
    not_found_count  NUMBER(10,0) DEFAULT 0 NOT NULL,
    failed_count     NUMBER(10,0) DEFAULT 0 NOT NULL,
    message          VARCHAR2(4000),
    CONSTRAINT pk_jira_sync_run PRIMARY KEY (id)
);

CREATE INDEX idx_jira_sync_run_started ON IT_jira_sync_run (started_at);
