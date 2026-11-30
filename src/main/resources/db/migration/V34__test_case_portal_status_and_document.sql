-- Test cases: the execution status moves to a new portal_status column (everything the application did with status
-- now uses portal_status) and status is cleared and left empty. Test cases also get an optional .docx document,
-- stored in its own table.
--
-- ArchiveService copies test cases with "INSERT INTO IT_test_case_archive SELECT t.*, :at, :by", so the archive is
-- rebuilt to keep the live table's columns, in order, followed by archived_at and archived_by (as V28/V31 did).

ALTER TABLE crqa.it_test_case ADD COLUMN IF NOT EXISTS portal_status character varying(30);

UPDATE crqa.it_test_case
   SET portal_status = COALESCE(status, 'NOT_EXECUTED'),
       status = NULL
 WHERE portal_status IS NULL;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_schema = 'crqa' AND table_name = 'it_test_case_archive'
                   AND column_name = 'portal_status') THEN

    ALTER TABLE crqa.it_test_case_archive RENAME TO it_test_case_archive_old;

    CREATE TABLE crqa.it_test_case_archive AS SELECT * FROM crqa.it_test_case WHERE false;
    ALTER TABLE crqa.it_test_case_archive
      ADD COLUMN archived_at timestamp without time zone,
      ADD COLUMN archived_by bigint;

    -- Archived rows get the same treatment: their status moves to portal_status.
    INSERT INTO crqa.it_test_case_archive
      (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, status, portal_status, archived_at, archived_by)
    SELECT id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, NULL, COALESCE(status, 'NOT_EXECUTED'), archived_at, archived_by
    FROM crqa.it_test_case_archive_old;

    DROP TABLE crqa.it_test_case_archive_old;
  END IF;
END $$;

-- The test case's .docx document (at most one per test case), kept in the database.
CREATE TABLE IF NOT EXISTS crqa.it_test_case_document (
    test_case_id      bigint NOT NULL,
    file_name         character varying(255) NOT NULL,
    content_type      character varying(150),
    size_bytes        bigint NOT NULL,
    content           bytea NOT NULL,
    uploaded_by       bigint,
    uploaded_by_name  character varying(255),
    uploaded_at       timestamp without time zone NOT NULL,
    CONSTRAINT pk_test_case_document PRIMARY KEY (test_case_id),
    CONSTRAINT fk_test_case_document_tc FOREIGN KEY (test_case_id)
        REFERENCES crqa.it_test_case (id) ON DELETE CASCADE
);
