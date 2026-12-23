ALTER TABLE admission_eligibility_criteria
  ADD COLUMN IF NOT EXISTS minimum_uce_passes INT NOT NULL DEFAULT 5,
  ADD COLUMN IF NOT EXISTS minimum_uace_principal_passes INT NOT NULL DEFAULT 2,
  ADD COLUMN IF NOT EXISTS same_sitting_required BOOLEAN NOT NULL DEFAULT TRUE,
  ADD COLUMN IF NOT EXISTS essential_subjects JSON,
  ADD COLUMN IF NOT EXISTS relevant_subjects JSON,
  ADD COLUMN IF NOT EXISTS desirable_subjects JSON,
  ADD COLUMN IF NOT EXISTS subsidiary_subjects JSON,
  ADD COLUMN IF NOT EXISTS max_principal_subjects INT NOT NULL DEFAULT 3,
  ADD COLUMN IF NOT EXISTS max_essential_subjects INT NOT NULL DEFAULT 2,
  ADD COLUMN IF NOT EXISTS third_best_essential_weight INT NOT NULL DEFAULT 2,
  ADD COLUMN IF NOT EXISTS olevel_grade_weights JSON,
  ADD COLUMN IF NOT EXISTS available_places INT NOT NULL DEFAULT 0,
  ADD COLUMN IF NOT EXISTS selection_method VARCHAR(40) NOT NULL DEFAULT 'MERIT_RANKING',
  ADD COLUMN IF NOT EXISTS tie_breaking VARCHAR(80),
  ADD COLUMN IF NOT EXISTS scheme_adjustments JSON,
  ADD COLUMN IF NOT EXISTS effective_from DATE,
  ADD COLUMN IF NOT EXISTS effective_to DATE;

UPDATE admission_eligibility_criteria
   SET essential_subjects = '[]', relevant_subjects = '[]', desirable_subjects = '[]',
       subsidiary_subjects = '[]', olevel_grade_weights = '{}', scheme_adjustments = '{}'
 WHERE essential_subjects IS NULL;
