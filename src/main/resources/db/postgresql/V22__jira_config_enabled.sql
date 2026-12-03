SET search_path TO crqa;

ALTER TABLE IT_jira_config ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT TRUE;
