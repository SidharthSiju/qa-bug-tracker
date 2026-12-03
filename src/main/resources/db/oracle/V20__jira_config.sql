CREATE TABLE IT_jira_config (
    id NUMBER(19,0) NOT NULL PRIMARY KEY,
    base_url VARCHAR2(500 CHAR),
    email VARCHAR2(255 CHAR),
    api_token VARCHAR2(500 CHAR),
    max_results NUMBER(10,0) DEFAULT 50 NOT NULL,
    timeout_seconds NUMBER(10,0) DEFAULT 30 NOT NULL,
    jql VARCHAR2(4000 CHAR),
    field_list VARCHAR2(4000 CHAR),
    status_list VARCHAR2(500 CHAR),
    updated_at TIMESTAMP,
    updated_by NUMBER(19,0)
);
