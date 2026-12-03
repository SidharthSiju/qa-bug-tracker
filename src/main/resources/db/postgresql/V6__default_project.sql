SET search_path TO crqa;

INSERT INTO project (id, project_code, project_name, description, active)
SELECT nextval('IT_project_seq'), 'DEFAULT', 'Default', 'Default project for change requests without an assigned project', TRUE
WHERE NOT EXISTS (SELECT 1 FROM project WHERE project_code = 'DEFAULT');
