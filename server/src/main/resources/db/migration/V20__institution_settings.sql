ALTER TABLE institutions
    ADD COLUMN short_name VARCHAR(30) NULL,
    ADD COLUMN location VARCHAR(200) NULL,
    ADD COLUMN email VARCHAR(180) NULL,
    ADD COLUMN phone VARCHAR(40) NULL,
    ADD COLUMN address VARCHAR(300) NULL,
    ADD COLUMN locale VARCHAR(10) NULL;

UPDATE institutions
SET short_name = code,
    location = 'Kampala, Uganda',
    locale = 'en-UG'
WHERE short_name IS NULL;
