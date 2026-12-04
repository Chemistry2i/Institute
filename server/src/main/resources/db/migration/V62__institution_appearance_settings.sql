ALTER TABLE institutions
    ADD COLUMN theme_primary_color VARCHAR(7) NOT NULL DEFAULT '#174A84',
    ADD COLUMN theme_secondary_color VARCHAR(7) NOT NULL DEFAULT '#16856B',
    ADD COLUMN theme_success_color VARCHAR(7) NOT NULL DEFAULT '#15803D',
    ADD COLUMN theme_warning_color VARCHAR(7) NOT NULL DEFAULT '#B45309',
    ADD COLUMN theme_danger_color VARCHAR(7) NOT NULL DEFAULT '#B91C1C',
    ADD COLUMN theme_info_color VARCHAR(7) NOT NULL DEFAULT '#0369A1',
    ADD COLUMN theme_mode VARCHAR(5) NOT NULL DEFAULT 'light';
