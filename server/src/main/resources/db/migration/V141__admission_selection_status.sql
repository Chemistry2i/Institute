ALTER TABLE admission_application
  ADD COLUMN selection_status VARCHAR(30) NOT NULL DEFAULT 'NOT_SELECTED',
  ADD COLUMN programme_rank INT;
