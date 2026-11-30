DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                 WHERE table_schema = 'crqa' AND table_name = 'it_bug_archive'
                   AND column_name = 'sla_escalated_at') THEN

    ALTER TABLE crqa.it_bug_archive RENAME TO it_bug_archive_old;

    CREATE TABLE crqa.it_bug_archive AS SELECT * FROM crqa.it_bug WHERE false;
    ALTER TABLE crqa.it_bug_archive
      ADD COLUMN archived_at timestamp without time zone,
      ADD COLUMN archived_by bigint;

    INSERT INTO crqa.it_bug_archive
      (id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
       actual_result, severity, priority, status, environment, application, module, reported_by,
       assigned_to, reported_at, assigned_at, fixed_at, retested_at, closed_at, resolution,
       resolution_comment, version, created_at, updated_at, sprint, defect_category, test_phase,
       external_defect_id, archived_at, archived_by)
    SELECT id, bug_number, cr_id, test_case_id, title, description, steps_to_reproduce, expected_result,
       actual_result, severity, priority, status, environment, application, module, reported_by,
       assigned_to, reported_at, assigned_at, fixed_at, retested_at, closed_at, resolution,
       resolution_comment, version, created_at, updated_at, sprint, defect_category, test_phase,
       external_defect_id, archived_at, archived_by
    FROM crqa.it_bug_archive_old;

    DROP TABLE crqa.it_bug_archive_old;
  END IF;
END $$;