-- Bugs created automatically for test cases created as FAIL. Oracle version of db/postgresql/V36__test_case_auto_bug.sql.

CREATE TABLE IT_test_case_auto_bug (
    bug_id        NUMBER(19,0) NOT NULL,
    test_case_id  NUMBER(19,0) NOT NULL,
    created_at    TIMESTAMP NOT NULL,
    CONSTRAINT pk_test_case_auto_bug PRIMARY KEY (bug_id),
    CONSTRAINT fk_tc_auto_bug_bug FOREIGN KEY (bug_id) REFERENCES IT_bug (id) ON DELETE CASCADE,
    CONSTRAINT fk_tc_auto_bug_tc FOREIGN KEY (test_case_id) REFERENCES IT_test_case (id) ON DELETE CASCADE
);

CREATE INDEX idx_tc_auto_bug_tc ON IT_test_case_auto_bug (test_case_id);
