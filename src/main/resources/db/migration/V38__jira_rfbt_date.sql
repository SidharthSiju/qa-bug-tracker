-- RFBT Date (JIRA customfield_10066) of each change request's story, kept with the rest of its JIRA sync state.
ALTER TABLE crqa.it_jira_cr_sync ADD COLUMN IF NOT EXISTS rfbt_date timestamp without time zone;
