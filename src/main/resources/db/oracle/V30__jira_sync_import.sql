-- JIRA sync, part 2: the sync also imports open JIRA stories that have no change request yet.
-- Oracle version of db/postgresql/V30__jira_sync_import.sql.

ALTER TABLE IT_jira_config ADD (sync_import_enabled NUMBER(1) DEFAULT 1 NOT NULL);
ALTER TABLE IT_jira_config ADD (sync_import_jql VARCHAR2(4000));

ALTER TABLE IT_jira_sync_run ADD (created_count NUMBER(10,0) DEFAULT 0 NOT NULL);
