SET search_path TO crqa;

UPDATE bug SET test_phase = 'DEV' WHERE test_phase IS NULL AND environment = 'DEV';
