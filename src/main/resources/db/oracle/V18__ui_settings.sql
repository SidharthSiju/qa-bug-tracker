CREATE TABLE IT_ui_settings (
    id NUMBER(19,0) NOT NULL PRIMARY KEY,
    theme VARCHAR2(20 CHAR) NOT NULL,
    font VARCHAR2(30 CHAR) NOT NULL,
    rows_per_page NUMBER(10,0) NOT NULL,
    updated_at TIMESTAMP,
    updated_by NUMBER(19,0)
);
