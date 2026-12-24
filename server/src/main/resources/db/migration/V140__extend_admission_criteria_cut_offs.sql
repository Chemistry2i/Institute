ALTER TABLE admission_eligibility_criteria
  ADD COLUMN minimum_uce_passes INT NOT NULL DEFAULT 5,
  ADD COLUMN minimum_uace_principal_passes INT NOT NULL DEFAULT 2,
  ADD COLUMN same_sitting_required BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN essential_subjects JSON,
  ADD COLUMN relevant_subjects JSON,
  ADD COLUMN desirable_subjects JSON,
  ADD COLUMN subsidiary_subjects JSON,
  ADD COLUMN max_principal_subjects INT NOT NULL DEFAULT 3,
  ADD COLUMN max_essential_subjects INT NOT NULL DEFAULT 2,
  ADD COLUMN third_best_essential_weight INT NOT NULL DEFAULT 2,
  ADD COLUMN olevel_grade_weights JSON,
  ADD COLUMN available_places INT NOT NULL DEFAULT 0,
  ADD COLUMN selection_method VARCHAR(40) NOT NULL DEFAULT 'MERIT_RANKING',
  ADD COLUMN tie_breaking VARCHAR(80),
  ADD COLUMN scheme_adjustments JSON,
  ADD COLUMN effective_from DATE,
  ADD COLUMN effective_to DATE;

UPDATE admission_eligibility_criteria
   SET essential_subjects = '[]', relevant_subjects = '[]', desirable_subjects = '[]',
       subsidiary_subjects = '[]', olevel_grade_weights = '{}', scheme_adjustments = '{}'
 WHERE essential_subjects IS NULL;
