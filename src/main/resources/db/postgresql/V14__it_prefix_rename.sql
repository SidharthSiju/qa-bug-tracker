SET search_path TO crqa;

ALTER TABLE users RENAME TO IT_users;
ALTER TABLE user_roles RENAME TO IT_user_roles;
ALTER TABLE project RENAME TO IT_project;
ALTER TABLE change_request RENAME TO IT_change_request;
ALTER TABLE cr_activity RENAME TO IT_cr_activity;
ALTER TABLE test_cycle RENAME TO IT_test_cycle;
ALTER TABLE test_case RENAME TO IT_test_case;
ALTER TABLE bug RENAME TO IT_bug;
ALTER TABLE bug_comment RENAME TO IT_bug_comment;
ALTER TABLE bug_attachment RENAME TO IT_bug_attachment;
ALTER TABLE bug_history RENAME TO IT_bug_history;
ALTER TABLE notification RENAME TO IT_notification;
ALTER TABLE audit_log RENAME TO IT_audit_log;
