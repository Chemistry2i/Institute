-- V136: digital library (e-book/repository item) lending

CREATE TABLE IF NOT EXISTS library_digital_loans (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    repository_item_id CHAR(36) NOT NULL,
    borrower_account_id CHAR(36) NOT NULL,
    borrower_label VARCHAR(200) NULL,
    borrowed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    due_at TIMESTAMP NULL,
    returned_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
