ALTER TABLE admission_applications
  ADD COLUMN phd_previous_degree VARCHAR(200),
  ADD COLUMN phd_research_title VARCHAR(300),
  ADD COLUMN phd_research_area VARCHAR(200),
  ADD COLUMN phd_concept_summary VARCHAR(2000);
