-- Testbook (Excel) files uploaded with a test case review. The file itself is kept in the database (content), one
-- row per upload so earlier versions stay downloadable. Rows go with their change request (ON DELETE CASCADE); this
-- table is not part of the change-request archive. Idempotent.

CREATE SEQUENCE IF NOT EXISTS crqa.it_cr_testbook_seq START WITH 1 INCREMENT BY 1 CACHE 1;

CREATE TABLE IF NOT EXISTS crqa.it_cr_testbook (
    id                bigint NOT NULL,
    cr_id             bigint NOT NULL,
    review_stage      character varying(30),
    file_name         character varying(255) NOT NULL,
    content_type      character varying(150),
    size_bytes        bigint NOT NULL,
    content           bytea NOT NULL,
    uploaded_by       bigint,
    uploaded_by_name  character varying(255),
    uploaded_at       timestamp without time zone NOT NULL,
    CONSTRAINT pk_cr_testbook PRIMARY KEY (id),
    CONSTRAINT fk_cr_testbook_cr FOREIGN KEY (cr_id) REFERENCES crqa.it_change_request (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_cr_testbook_cr ON crqa.it_cr_testbook (cr_id, uploaded_at);
