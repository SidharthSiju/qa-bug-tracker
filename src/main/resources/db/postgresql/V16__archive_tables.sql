SET search_path TO crqa;

CREATE TABLE IT_change_request_archive AS SELECT * FROM IT_change_request WHERE 1=0;
ALTER TABLE IT_change_request_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_change_request_archive ADD archived_by BIGINT;

CREATE TABLE IT_cr_activity_archive AS SELECT * FROM IT_cr_activity WHERE 1=0;
ALTER TABLE IT_cr_activity_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_cr_activity_archive ADD archived_by BIGINT;

CREATE TABLE IT_test_cycle_archive AS SELECT * FROM IT_test_cycle WHERE 1=0;
ALTER TABLE IT_test_cycle_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_test_cycle_archive ADD archived_by BIGINT;

CREATE TABLE IT_test_case_archive AS SELECT * FROM IT_test_case WHERE 1=0;
ALTER TABLE IT_test_case_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_test_case_archive ADD archived_by BIGINT;

CREATE TABLE IT_bug_archive AS SELECT * FROM IT_bug WHERE 1=0;
ALTER TABLE IT_bug_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_bug_archive ADD archived_by BIGINT;

CREATE TABLE IT_bug_comment_archive AS SELECT * FROM IT_bug_comment WHERE 1=0;
ALTER TABLE IT_bug_comment_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_bug_comment_archive ADD archived_by BIGINT;

CREATE TABLE IT_bug_attachment_archive AS SELECT * FROM IT_bug_attachment WHERE 1=0;
ALTER TABLE IT_bug_attachment_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_bug_attachment_archive ADD archived_by BIGINT;

CREATE TABLE IT_bug_history_archive AS SELECT * FROM IT_bug_history WHERE 1=0;
ALTER TABLE IT_bug_history_archive ADD archived_at TIMESTAMP;
ALTER TABLE IT_bug_history_archive ADD archived_by BIGINT;
