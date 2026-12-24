ALTER TABLE admission_applications
  ADD COLUMN admission_route VARCHAR(40) NOT NULL DEFAULT 'UACE_DIRECT';
