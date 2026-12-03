-- Oracle counterpart of db/postgresql/V28__fix_bug_archive_columns.sql (Oracle has no V28).
--
-- IT_bug_archive was created (V15) as a copy of IT_bug's columns, but IT_bug.sla_escalated_at was added later (V23)
-- and never to the archive. ArchiveService copies bugs with "INSERT INTO IT_bug_archive SELECT t.*, :at, :by", so on
-- Oracle archiving a bug - deleting a bug or a change request, or removing a test case's automatic bug - failed.
-- The archive is rebuilt from IT_bug's current columns (followed by archived_at, archived_by) and the archived rows
-- are copied back. The column list is read from the dictionary, and nothing happens when the archive is already
-- correct, so this is safe to run on any schema.

DECLARE
    v_missing NUMBER;
    v_cols    VARCHAR2(4000);
BEGIN
    SELECT COUNT(*) INTO v_missing
    FROM user_tab_columns
    WHERE table_name = 'IT_BUG_ARCHIVE' AND column_name = 'SLA_ESCALATED_AT';

    IF v_missing = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE IT_bug_archive RENAME TO IT_bug_archive_old';
        EXECUTE IMMEDIATE 'CREATE TABLE IT_bug_archive AS SELECT * FROM IT_bug WHERE 1=0';
        EXECUTE IMMEDIATE 'ALTER TABLE IT_bug_archive ADD (archived_at TIMESTAMP, archived_by NUMBER(19,0))';

        SELECT LISTAGG(column_name, ', ') WITHIN GROUP (ORDER BY column_id) INTO v_cols
        FROM user_tab_columns
        WHERE table_name = 'IT_BUG_ARCHIVE_OLD';

        EXECUTE IMMEDIATE 'INSERT INTO IT_bug_archive (' || v_cols || ') SELECT ' || v_cols
                || ' FROM IT_bug_archive_old';
        EXECUTE IMMEDIATE 'DROP TABLE IT_bug_archive_old';
    END IF;
END;
/
