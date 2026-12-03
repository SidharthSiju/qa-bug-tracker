SET search_path TO crqa;

ALTER TABLE IT_users ADD COLUMN email_notifications BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IT_mail_config (
    id BIGINT NOT NULL PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    host VARCHAR(255),
    port INT NOT NULL DEFAULT 25,
    username VARCHAR(255),
    password VARCHAR(255),
    from_address VARCHAR(255),
    start_tls BOOLEAN NOT NULL DEFAULT FALSE,
    timeout_seconds INT NOT NULL DEFAULT 20,
    updated_at TIMESTAMP,
    updated_by BIGINT
);
