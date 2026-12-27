ALTER TABLE room_allocations
    ADD COLUMN invoice_id CHAR(36) NULL,
    ADD CONSTRAINT uq_room_allocations_invoice UNIQUE (institution_id, invoice_id),
    ADD CONSTRAINT fk_room_allocations_invoice
        FOREIGN KEY (institution_id, invoice_id) REFERENCES invoices (institution_id, id);
