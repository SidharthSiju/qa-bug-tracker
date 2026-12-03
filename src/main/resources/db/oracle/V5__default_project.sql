INSERT INTO project (id, project_code, project_name, description, active)
SELECT IT_PROJECT_SEQ.NEXTVAL, 'DEFAULT', 'Default', 'Default project for change requests without an assigned project', 1
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM project WHERE project_code = 'DEFAULT');
