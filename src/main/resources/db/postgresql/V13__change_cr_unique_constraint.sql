SET search_path TO crqa;

ALTER TABLE change_request DROP CONSTRAINT IF EXISTS change_request_cr_number_key;

ALTER TABLE change_request ADD CONSTRAINT uq_change_request_cr_number_name UNIQUE (cr_number, cr_name);
