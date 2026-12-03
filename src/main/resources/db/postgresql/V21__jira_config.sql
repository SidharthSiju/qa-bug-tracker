SET search_path TO crqa;

CREATE TABLE IT_jira_config (
    id BIGINT NOT NULL PRIMARY KEY,
    base_url VARCHAR(500),
    email VARCHAR(255),
    api_token VARCHAR(500),
    max_results INT NOT NULL DEFAULT 50,
    timeout_seconds INT NOT NULL DEFAULT 30,
    jql VARCHAR(4000),
    field_list VARCHAR(4000),
    status_list VARCHAR(500),
    updated_at TIMESTAMP,
    updated_by BIGINT
);
