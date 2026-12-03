SET search_path TO crqa;

ALTER TABLE change_request ADD COLUMN tc_review_status VARCHAR(30);
