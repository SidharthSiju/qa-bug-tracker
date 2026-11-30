-- A change request keeps only its latest testbook. Oracle version of db/postgresql/V33__cr_testbook_latest_only.sql.

DELETE FROM IT_cr_testbook t
WHERE EXISTS (SELECT 1 FROM IT_cr_testbook n
              WHERE n.cr_id = t.cr_id
                AND (n.uploaded_at > t.uploaded_at OR (n.uploaded_at = t.uploaded_at AND n.id > t.id)));

CREATE UNIQUE INDEX uq_cr_testbook_cr ON IT_cr_testbook (cr_id);
