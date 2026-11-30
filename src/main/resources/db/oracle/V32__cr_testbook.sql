-- Testbook (Excel) files uploaded with a test case review, kept in the database. Oracle version of
-- db/postgresql/V32__cr_testbook.sql.

CREATE SEQUENCE IT_CR_TESTBOOK_SEQ START WITH 1 INCREMENT BY 1 NOCACHE NOCYCLE;

CREATE TABLE IT_cr_testbook (
    id                NUMBER(19,0) NOT NULL,
    cr_id             NUMBER(19,0) NOT NULL,
    review_stage      VARCHAR2(30),
    file_name         VARCHAR2(255) NOT NULL,
    content_type      VARCHAR2(150),
    size_bytes        NUMBER(19,0) NOT NULL,
    content           BLOB NOT NULL,
    uploaded_by       NUMBER(19,0),
    uploaded_by_name  VARCHAR2(255),
    uploaded_at       TIMESTAMP NOT NULL,
    CONSTRAINT pk_cr_testbook PRIMARY KEY (id),
    CONSTRAINT fk_cr_testbook_cr FOREIGN KEY (cr_id) REFERENCES IT_change_request (id) ON DELETE CASCADE
);

CREATE INDEX idx_cr_testbook_cr ON IT_cr_testbook (cr_id, uploaded_at);
