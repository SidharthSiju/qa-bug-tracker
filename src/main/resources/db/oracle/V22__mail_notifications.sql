ALTER TABLE IT_users ADD (email_notifications NUMBER(1) DEFAULT 1 NOT NULL);

CREATE TABLE IT_mail_config (
    id NUMBER(19,0) NOT NULL PRIMARY KEY,
    enabled NUMBER(1) DEFAULT 0 NOT NULL,
    host VARCHAR2(255 CHAR),
    port NUMBER(10,0) DEFAULT 25 NOT NULL,
    username VARCHAR2(255 CHAR),
    password VARCHAR2(255 CHAR),
    from_address VARCHAR2(255 CHAR),
    start_tls NUMBER(1) DEFAULT 0 NOT NULL,
    timeout_seconds NUMBER(10,0) DEFAULT 20 NOT NULL,
    updated_at TIMESTAMP,
    updated_by NUMBER(19,0)
);
