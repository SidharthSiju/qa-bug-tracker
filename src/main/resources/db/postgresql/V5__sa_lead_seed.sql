SET search_path TO crqa;

INSERT INTO users (id, username, display_name, email, password, active)
SELECT nextval('IT_users_seq'), 'sa.lead', 'SA Lead', 'sa.lead@example.com',
       '$2y$10$Bm2kPaJGeuk0isX8rbbHBesZ.X34/yuxK3Ij39mE6B7RGgnhWMPZa', TRUE
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'sa.lead');

INSERT INTO user_roles (user_id, role)
SELECT id, 'SA_LEAD' FROM users WHERE username = 'sa.lead';
