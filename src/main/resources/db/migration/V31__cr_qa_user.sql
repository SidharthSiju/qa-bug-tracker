-- A "QA" user on change requests (the QA engineer working on the CR, next to the QA Lead).
--
-- ArchiveService copies a change request with "INSERT INTO IT_change_request_archive SELECT t.*, :at, :by", so the
-- archive must keep exactly the live table's columns, in the same order, followed by archived_at and archived_by.
-- PostgreSQL can only append a column, which would put qa_id after archived_by in the archive, so the archive is
-- rebuilt from the live table's new shape and its rows are copied back (the same technique as V28 for bugs).

ALTER TABLE crqa.it_change_request ADD COLUMN IF NOT EXISTS qa_id bigint;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.table_constraints
                 WHERE table_schema = 'crqa' AND table_name = 'it_change_request'
                   AND constraint_name = 'fk_cr_qa') THEN
    ALTER TABLE crqa.it_change_request
      ADD CONSTRAINT fk_cr_qa FOREIGN KEY (qa_id) REFERENCES crqa.it_users (id);
  END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_cr_qa ON crqa.it_change_request (qa_id);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_schema = 'crqa' AND table_name = 'it_change_request_archive'
                   AND column_name = 'qa_id') THEN

    ALTER TABLE crqa.it_change_request_archive RENAME TO it_change_request_archive_old;

    CREATE TABLE crqa.it_change_request_archive AS SELECT * FROM crqa.it_change_request WHERE false;
    ALTER TABLE crqa.it_change_request_archive
      ADD COLUMN archived_at timestamp without time zone,
      ADD COLUMN archived_by bigint;

    INSERT INTO crqa.it_change_request_archive
      (id, cr_number, cr_name, description, project_id, environment, priority, complexity,
       development_owner_id, qa_lead_id, sa_id, status, planned_start_date, planned_end_date,
       actual_start_date, actual_end_date, created_by, created_at, updated_by, updated_at, version,
       sprint_name, story_number, dac_submit_date, hld_submit_date, tc_review_status,
       archived_at, archived_by)
    SELECT id, cr_number, cr_name, description, project_id, environment, priority, complexity,
       development_owner_id, qa_lead_id, sa_id, status, planned_start_date, planned_end_date,
       actual_start_date, actual_end_date, created_by, created_at, updated_by, updated_at, version,
       sprint_name, story_number, dac_submit_date, hld_submit_date, tc_review_status,
       archived_at, archived_by
    FROM crqa.it_change_request_archive_old;

    DROP TABLE crqa.it_change_request_archive_old;
  END IF;
END $$;
