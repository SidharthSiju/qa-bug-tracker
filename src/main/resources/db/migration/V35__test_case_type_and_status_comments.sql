-- Test cases get the testbook's "Type" (Positive / Negative ...) and "Status Comments" columns as fields.
-- The test case archive is rebuilt so it keeps the live table's columns in order (ArchiveService copies with
-- SELECT t.*), as V34 did.

ALTER TABLE crqa.it_test_case ADD COLUMN IF NOT EXISTS test_type character varying(50);
ALTER TABLE crqa.it_test_case ADD COLUMN IF NOT EXISTS status_comments character varying(4000);

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_schema = 'crqa' AND table_name = 'it_test_case_archive'
                   AND column_name = 'test_type') THEN

    ALTER TABLE crqa.it_test_case_archive RENAME TO it_test_case_archive_old;

    CREATE TABLE crqa.it_test_case_archive AS SELECT * FROM crqa.it_test_case WHERE false;
    ALTER TABLE crqa.it_test_case_archive
      ADD COLUMN archived_at timestamp without time zone,
      ADD COLUMN archived_by bigint;

    INSERT INTO crqa.it_test_case_archive (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, status, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, portal_status, archived_at, archived_by)
    SELECT id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, status, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, portal_status, archived_at, archived_by FROM crqa.it_test_case_archive_old;

    DROP TABLE crqa.it_test_case_archive_old;
  END IF;
END $$;
