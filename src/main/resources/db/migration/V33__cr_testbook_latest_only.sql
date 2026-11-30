-- A change request keeps only its latest testbook: drop the older uploads stored since V32, then enforce one
-- testbook per change request. Idempotent.

DELETE FROM crqa.it_cr_testbook t
WHERE EXISTS (SELECT 1 FROM crqa.it_cr_testbook n
              WHERE n.cr_id = t.cr_id
                AND (n.uploaded_at > t.uploaded_at OR (n.uploaded_at = t.uploaded_at AND n.id > t.id)));

CREATE UNIQUE INDEX IF NOT EXISTS uq_cr_testbook_cr ON crqa.it_cr_testbook (cr_id);
