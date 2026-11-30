-- JIRA sync, part 2: the sync also imports open JIRA stories that have no change request yet.
-- sync_import_enabled / sync_import_jql drive that search (Administration -> JIRA Configuration); created_count
-- records how many change requests a run created. Idempotent, like V29.

ALTER TABLE crqa.it_jira_config ADD COLUMN IF NOT EXISTS sync_import_enabled boolean DEFAULT true NOT NULL;
ALTER TABLE crqa.it_jira_config ADD COLUMN IF NOT EXISTS sync_import_jql character varying(4000);

ALTER TABLE crqa.it_jira_sync_run ADD COLUMN IF NOT EXISTS created_count integer DEFAULT 0 NOT NULL;
