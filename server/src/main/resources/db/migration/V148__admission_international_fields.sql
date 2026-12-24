ALTER TABLE admission_applications
  ADD COLUMN intl_country VARCHAR(80),
  ADD COLUMN intl_qualification_system VARCHAR(120),
  ADD COLUMN intl_qualification_name VARCHAR(200),
  ADD COLUMN intl_awarding_body VARCHAR(200),
  ADD COLUMN intl_examination_year INT;
