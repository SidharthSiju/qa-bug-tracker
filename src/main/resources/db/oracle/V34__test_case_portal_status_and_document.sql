-- Test cases: execution status moves to portal_status, status is cleared; optional .docx document per test case.
-- Oracle version of db/postgresql/V34__test_case_portal_status_and_document.sql.

ALTER TABLE IT_test_case ADD (portal_status VARCHAR2(30 CHAR));

UPDATE IT_test_case
   SET portal_status = COALESCE(status, 'NOT_EXECUTED'),
       status = NULL
 WHERE portal_status IS NULL;

ALTER TABLE IT_test_case_archive RENAME TO IT_tc_archive_old;
CREATE TABLE IT_test_case_archive AS SELECT * FROM IT_test_case WHERE 1=0;
ALTER TABLE IT_test_case_archive ADD (archived_at TIMESTAMP, archived_by NUMBER(19,0));

INSERT INTO IT_test_case_archive
  (id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, status, portal_status, archived_at, archived_by)
SELECT id, test_case_number, cr_id, cycle_id, title, description, expected_result, actual_result, executed_by, executed_at, precondition, test_steps, priority, labels, issue_type, story_link, epic_link, issue_link, NULL, COALESCE(status, 'NOT_EXECUTED'), archived_at, archived_by
FROM IT_tc_archive_old;

DROP TABLE IT_tc_archive_old;

CREATE TABLE IT_test_case_document (
    test_case_id      NUMBER(19,0) NOT NULL,
    file_name         VARCHAR2(255) NOT NULL,
    content_type      VARCHAR2(150),
    size_bytes        NUMBER(19,0) NOT NULL,
    content           BLOB NOT NULL,
    uploaded_by       NUMBER(19,0),
    uploaded_by_name  VARCHAR2(255),
    uploaded_at       TIMESTAMP NOT NULL,
    CONSTRAINT pk_test_case_document PRIMARY KEY (test_case_id),
    CONSTRAINT fk_test_case_document_tc FOREIGN KEY (test_case_id) REFERENCES IT_test_case (id) ON DELETE CASCADE
);
