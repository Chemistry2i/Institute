ALTER TABLE admission_application
  ADD COLUMN IF NOT EXISTS phd_previous_degree VARCHAR(200),
  ADD COLUMN IF NOT EXISTS phd_research_title VARCHAR(300),
  ADD COLUMN IF NOT EXISTS phd_research_area VARCHAR(200),
  ADD COLUMN IF NOT EXISTS phd_concept_summary VARCHAR(2000);
