SET search_path TO crqa;

ALTER TABLE test_case ADD COLUMN precondition VARCHAR(4000);
ALTER TABLE test_case ADD COLUMN test_steps VARCHAR(4000);
ALTER TABLE test_case ADD COLUMN priority VARCHAR(30);
ALTER TABLE test_case ADD COLUMN labels VARCHAR(500);
ALTER TABLE test_case ADD COLUMN issue_type VARCHAR(50);
ALTER TABLE test_case ADD COLUMN story_link VARCHAR(100);
ALTER TABLE test_case ADD COLUMN epic_link VARCHAR(100);
ALTER TABLE test_case ADD COLUMN issue_link VARCHAR(100);
