ALTER TABLE change_request ADD (sprint_name VARCHAR2(100 CHAR));

UPDATE change_request SET sprint_name = 'Sprint 24' WHERE sprint_name IS NULL;
