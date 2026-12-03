INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'admin', 'System Administrator', 'admin@example.com', '$2y$10$nttYnFrfouKcgz9laM5GOO4RgN6XVoKImIP50tJ78N0Ma8eZNDFhe', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'cr.manager', 'CR Manager', 'cr.manager@example.com', '$2y$10$DFFwzIxvU/9m4cdSdHxpW./zmmnh.VlBZ3AJItAD4xn4PLbbljObu', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'qa.lead', 'QA Lead', 'qa.lead@example.com', '$2y$10$Bm2kPaJGeuk0isX8rbbHBesZ.X34/yuxK3Ij39mE6B7RGgnhWMPZa', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'qa.tester', 'QA Tester', 'qa.tester@example.com', '$2y$10$Bm2kPaJGeuk0isX8rbbHBesZ.X34/yuxK3Ij39mE6B7RGgnhWMPZa', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'developer', 'Developer', 'developer@example.com', '$2y$10$ZtGbi9hgOy42FTnUTlz0seHGecK.OYilari3nPIOwHkjvYPsaGmhq', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'viewer', 'Read Only Viewer', 'viewer@example.com', '$2y$10$Vb6LZvlxTK/7ruINP9J1au5UmYUop3s9WDGKBHs4ojtXTXZK73VfW', 1);
INSERT INTO users (id, username, display_name, email, password, active) VALUES (IT_USERS_SEQ.NEXTVAL, 'sa.lead', 'SA Lead', 'sa.lead@example.com', '$2y$10$Bm2kPaJGeuk0isX8rbbHBesZ.X34/yuxK3Ij39mE6B7RGgnhWMPZa', 1);

INSERT INTO user_roles (user_id, role) SELECT id, 'ADMIN' FROM users WHERE username = 'admin';
INSERT INTO user_roles (user_id, role) SELECT id, 'CR_MANAGER' FROM users WHERE username = 'cr.manager';
INSERT INTO user_roles (user_id, role) SELECT id, 'QA_LEAD' FROM users WHERE username = 'qa.lead';
INSERT INTO user_roles (user_id, role) SELECT id, 'QA_TESTER' FROM users WHERE username = 'qa.tester';
INSERT INTO user_roles (user_id, role) SELECT id, 'DEVELOPER' FROM users WHERE username = 'developer';
INSERT INTO user_roles (user_id, role) SELECT id, 'QA_VIEWER' FROM users WHERE username = 'viewer';
INSERT INTO user_roles (user_id, role) SELECT id, 'SA_LEAD' FROM users WHERE username = 'sa.lead';

INSERT INTO project (id, project_code, project_name, description, active) VALUES (IT_PROJECT_SEQ.NEXTVAL, 'PAYMENT', 'Payment Portal', 'Customer payment processing', 1);
INSERT INTO project (id, project_code, project_name, description, active) VALUES (IT_PROJECT_SEQ.NEXTVAL, 'CRM', 'CRM Platform', 'Customer relationship management', 1);
INSERT INTO project (id, project_code, project_name, description, active) VALUES (IT_PROJECT_SEQ.NEXTVAL, 'BILLING', 'Billing System', 'Invoice and billing', 1);
