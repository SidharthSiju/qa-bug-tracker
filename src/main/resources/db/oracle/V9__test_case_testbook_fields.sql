ALTER TABLE test_case ADD (
    precondition VARCHAR2(4000 CHAR),
    test_steps VARCHAR2(4000 CHAR),
    priority VARCHAR2(30 CHAR),
    labels VARCHAR2(500 CHAR),
    issue_type VARCHAR2(50 CHAR),
    story_link VARCHAR2(100 CHAR),
    epic_link VARCHAR2(100 CHAR),
    issue_link VARCHAR2(100 CHAR)
);
