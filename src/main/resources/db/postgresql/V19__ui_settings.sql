SET search_path TO crqa;

CREATE TABLE IT_ui_settings (
    id BIGINT NOT NULL PRIMARY KEY,
    theme VARCHAR(20) NOT NULL,
    font VARCHAR(30) NOT NULL,
    rows_per_page INT NOT NULL,
    updated_at TIMESTAMP,
    updated_by BIGINT
);
