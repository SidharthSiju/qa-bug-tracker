SET search_path TO crqa;

ALTER TABLE change_request ADD COLUMN sprint_name VARCHAR(100);

UPDATE change_request SET sprint_name = 'Sprint 24' WHERE sprint_name IS NULL;
