ALTER TABLE IT_mail_config ADD (
    transport VARCHAR2(20 CHAR) DEFAULT 'SMTP' NOT NULL,
    soap_endpoint VARCHAR2(1000 CHAR),
    soap_username VARCHAR2(255 CHAR),
    soap_password VARCHAR2(255 CHAR),
    soap_payload VARCHAR2(4000 CHAR),
    soap_variables VARCHAR2(2000 CHAR)
);
