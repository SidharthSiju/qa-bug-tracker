-- A "QA" user on change requests. Oracle version of db/postgresql/V31__cr_qa_user.sql: the archive is rebuilt so
-- its columns stay the live table's columns, in order, followed by archived_at and archived_by
-- (ArchiveService copies rows with SELECT t.*).

ALTER TABLE IT_change_request ADD (qa_id NUMBER(19,0));
ALTER TABLE IT_change_request ADD CONSTRAINT fk_cr_qa FOREIGN KEY (qa_id) REFERENCES IT_users(id);
CREATE INDEX idx_cr_qa ON IT_change_request (qa_id);

ALTER TABLE IT_change_request_archive RENAME TO IT_cr_archive_old;
CREATE TABLE IT_change_request_archive AS SELECT * FROM IT_change_request WHERE 1=0;
ALTER TABLE IT_change_request_archive ADD (archived_at TIMESTAMP, archived_by NUMBER(19,0));

INSERT INTO IT_change_request_archive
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
FROM IT_cr_archive_old;

DROP TABLE IT_cr_archive_old;
