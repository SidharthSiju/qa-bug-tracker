SET search_path TO crqa;

ALTER TABLE change_request ADD COLUMN story_number VARCHAR(100);
