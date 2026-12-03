SET search_path TO crqa;

ALTER TABLE IT_bug ADD COLUMN sla_escalated_at TIMESTAMP;
