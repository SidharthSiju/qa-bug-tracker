-- Bugs the application creates automatically for test cases created as FAIL (from a testbook). The link tells which
-- bug to remove when the test case later passes. A link goes with its bug or its test case (ON DELETE CASCADE).
-- Idempotent.

CREATE TABLE IF NOT EXISTS crqa.it_test_case_auto_bug (
    bug_id        bigint NOT NULL,
    test_case_id  bigint NOT NULL,
    created_at    timestamp without time zone NOT NULL,
    CONSTRAINT pk_test_case_auto_bug PRIMARY KEY (bug_id),
    CONSTRAINT fk_tc_auto_bug_bug FOREIGN KEY (bug_id) REFERENCES crqa.it_bug (id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_auto_bug_tc FOREIGN KEY (test_case_id) REFERENCES crqa.it_test_case (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_tc_auto_bug_tc ON crqa.it_test_case_auto_bug (test_case_id);
