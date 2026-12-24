ALTER TABLE admission_applications
  ADD COLUMN selection_status VARCHAR(30) NOT NULL DEFAULT 'NOT_SELECTED',
  ADD COLUMN programme_rank INT;
