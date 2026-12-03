ALTER TABLE crqa.bug ADD sprint VARCHAR(50);
ALTER TABLE crqa.bug ADD defect_category VARCHAR(60);
ALTER TABLE crqa.bug ADD test_phase VARCHAR(20);
ALTER TABLE crqa.bug ADD external_defect_id VARCHAR(100);

CREATE INDEX idx_bug_defect_category ON crqa.bug(defect_category);
CREATE INDEX idx_bug_test_phase ON crqa.bug(test_phase);
CREATE INDEX idx_bug_sprint ON crqa.bug(sprint);
