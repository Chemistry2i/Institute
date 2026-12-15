-- V135: alumni chapters and memberships

CREATE TABLE IF NOT EXISTS alumni_chapters (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    name VARCHAR(200) NOT NULL,
    region VARCHAR(120) NULL,
    description VARCHAR(2000) NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_by CHAR(36) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_alumni_chapters_name (institution_id, name)
);

CREATE TABLE IF NOT EXISTS alumni_chapter_memberships (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    chapter_id CHAR(36) NOT NULL,
    alumni_profile_id CHAR(36) NOT NULL,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_alumni_chapter_membership (chapter_id, alumni_profile_id)
);
