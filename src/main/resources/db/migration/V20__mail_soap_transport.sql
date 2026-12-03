ALTER TABLE crqa.IT_mail_config ADD COLUMN transport VARCHAR(20) NOT NULL DEFAULT 'SMTP';
ALTER TABLE crqa.IT_mail_config ADD COLUMN soap_endpoint VARCHAR(1000);
ALTER TABLE crqa.IT_mail_config ADD COLUMN soap_username VARCHAR(255);
ALTER TABLE crqa.IT_mail_config ADD COLUMN soap_password VARCHAR(255);
ALTER TABLE crqa.IT_mail_config ADD COLUMN soap_payload VARCHAR(4000);
ALTER TABLE crqa.IT_mail_config ADD COLUMN soap_variables VARCHAR(2000);
