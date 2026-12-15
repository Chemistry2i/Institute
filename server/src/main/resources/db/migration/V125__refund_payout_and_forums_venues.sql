-- V125: Refund payout execution columns, course discussion forums, and exam venues

ALTER TABLE refund_requests
    ADD COLUMN payout_reference VARCHAR(100) NULL,
    ADD COLUMN paid_out_at DATETIME(6) NULL,
    ADD COLUMN paid_out_by CHAR(36) NULL;

CREATE TABLE IF NOT EXISTS course_discussion_forums (
    id CHAR(36) NOT NULL PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    course_offering_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000) NULL,
    created_by CHAR(36) NULL,
    locked BIT(1) NOT NULL DEFAULT b'0',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_course_forums_inst_offering (institution_id, course_offering_id)
);

CREATE TABLE IF NOT EXISTS course_discussion_posts (
    id CHAR(36) NOT NULL PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    forum_id CHAR(36) NOT NULL,
    author_user_id CHAR(36) NOT NULL,
    author_name VARCHAR(160) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_course_posts_inst_forum (institution_id, forum_id)
);

CREATE TABLE IF NOT EXISTS exam_venues (
    id CHAR(36) NOT NULL PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(150) NOT NULL,
    campus_id CHAR(36) NULL,
    building VARCHAR(120) NULL,
    seating_capacity INT NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    UNIQUE KEY uq_exam_venues_inst_code (institution_id, code)
);
