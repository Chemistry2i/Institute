-- V129: fee-schedule dimension master tables (academic years, semesters, programme versions)
-- FeeSchedule already carries academicYearId/semesterId/programmeVersionId columns (V88);
-- these tables give those dimensions real, selectable records.

CREATE TABLE IF NOT EXISTS academic_years (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(60) NOT NULL,
    starts_on DATE NULL,
    ends_on DATE NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_academic_years_code (institution_id, code)
);

CREATE TABLE IF NOT EXISTS academic_semesters (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    academic_year_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(60) NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_academic_semesters_code (institution_id, academic_year_id, code)
);

CREATE TABLE IF NOT EXISTS programme_versions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(120) NOT NULL,
    effective_from DATE NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_programme_versions_code (institution_id, programme_id, code)
);

-- Seed academic years from existing academic periods (one row per institution/year).
INSERT INTO academic_years (id, institution_id, code, name, starts_on, ends_on)
SELECT UUID(), p.institution_id, p.academic_year, p.academic_year, MIN(p.starts_on), MAX(p.ends_on)
FROM academic_periods p
GROUP BY p.institution_id, p.academic_year;

-- Seed semesters from the semester values present in existing periods.
INSERT INTO academic_semesters (id, institution_id, academic_year_id, code, name)
SELECT UUID(), p.institution_id, y.id, p.semester,
       CASE p.semester WHEN 'SEMESTER_ONE' THEN 'Semester I'
                       WHEN 'SEMESTER_TWO' THEN 'Semester II'
                       WHEN 'SUMMER' THEN 'Summer'
                       ELSE p.semester END
FROM academic_periods p
JOIN academic_years y ON y.institution_id = p.institution_id AND y.code = p.academic_year
GROUP BY p.institution_id, y.id, p.semester;

-- Seed a default current version for every existing programme.
INSERT INTO programme_versions (id, institution_id, programme_id, code, name)
SELECT UUID(), pr.institution_id, pr.id, CONCAT(pr.code, '-V1'), CONCAT('Current version — ', pr.name)
FROM programmes pr;
