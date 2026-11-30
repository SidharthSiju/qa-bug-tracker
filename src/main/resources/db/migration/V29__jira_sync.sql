-- JIRA sync: automatic (scheduled) and manual refresh of change requests that are not closed yet.
--
-- The per-CR sync state lives in its own table instead of new columns on IT_change_request, because
-- ArchiveService copies change requests with "INSERT INTO IT_change_request_archive SELECT t.*, ..." and a new
-- column on the live table would break that copy (the same problem V28 fixed for bugs). Rows are removed with the
-- change request (ON DELETE CASCADE). Every statement is idempotent so it is safe on a database built from the
-- consolidated script as well.

ALTER TABLE crqa.it_jira_config ADD COLUMN IF NOT EXISTS auto_sync_enabled boolean DEFAULT false NOT NULL;

CREATE TABLE IF NOT EXISTS crqa.it_jira_cr_sync (
    cr_id              bigint NOT NULL,
    jira_key           character varying(100),
    jira_status        character varying(100),
    closed_in_jira     boolean DEFAULT false NOT NULL,
    last_synced_at     timestamp without time zone,
    last_changed_at    timestamp without time zone,
    sync_error         character varying(1000),
    CONSTRAINT pk_jira_cr_sync PRIMARY KEY (cr_id),
    CONSTRAINT fk_jira_cr_sync_cr FOREIGN KEY (cr_id) REFERENCES crqa.it_change_request (id) ON DELETE CASCADE
);

CREATE SEQUENCE IF NOT EXISTS crqa.it_jira_sync_run_seq START WITH 1 INCREMENT BY 1 CACHE 1;

CREATE TABLE IF NOT EXISTS crqa.it_jira_sync_run (
    id               bigint NOT NULL,
    trigger_type     character varying(20) NOT NULL,
    triggered_by     character varying(100),
    started_at       timestamp without time zone NOT NULL,
    finished_at      timestamp without time zone,
    outcome          character varying(20) NOT NULL,
    checked_count    integer DEFAULT 0 NOT NULL,
    updated_count    integer DEFAULT 0 NOT NULL,
    unchanged_count  integer DEFAULT 0 NOT NULL,
    not_found_count  integer DEFAULT 0 NOT NULL,
    failed_count     integer DEFAULT 0 NOT NULL,
    message          character varying(4000),
    CONSTRAINT pk_jira_sync_run PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_jira_sync_run_started ON crqa.it_jira_sync_run (started_at);
