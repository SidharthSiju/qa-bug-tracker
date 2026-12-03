SET search_path TO crqa;

ALTER TABLE change_request ADD COLUMN dac_submit_date TIMESTAMP;
ALTER TABLE change_request ADD COLUMN hld_submit_date TIMESTAMP;
