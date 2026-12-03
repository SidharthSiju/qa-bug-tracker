ALTER TABLE bug ADD (
    sprint VARCHAR2(50 CHAR),
    defect_category VARCHAR2(60 CHAR),
    test_phase VARCHAR2(20 CHAR),
    external_defect_id VARCHAR2(100 CHAR)
);

CREATE INDEX idx_bug_defect_category ON bug(defect_category);
CREATE INDEX idx_bug_test_phase ON bug(test_phase);
CREATE INDEX idx_bug_sprint ON bug(sprint);

UPDATE bug SET sprint = 'Sprint 24' WHERE sprint IS NULL;

UPDATE bug SET test_phase = environment
WHERE test_phase IS NULL AND environment IN ('SIT', 'UAT', 'PROD');

UPDATE bug SET defect_category = CASE status
        WHEN 'CLOSED' THEN 'SIT_FIXED_VERIFIED'
        WHEN 'REJECTED' THEN 'NOT_A_BUG'
        WHEN 'REOPENED' THEN 'SIT_REGRESSION_REOPENED_IN_UAT'
        ELSE 'SIT_OPEN'
    END
WHERE defect_category IS NULL;
