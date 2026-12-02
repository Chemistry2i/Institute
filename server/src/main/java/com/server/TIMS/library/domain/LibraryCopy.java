package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "library_copies")
public class LibraryCopy extends InstitutionScopedEntity {
    @Column(name = "catalogue_item_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID catalogueItemId;

    @Column(nullable = false, length = 50)
    private String barcode;

    @Column(nullable = false, length = 100)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LibraryCopyStatus status = LibraryCopyStatus.AVAILABLE;

    protected LibraryCopy() {
    }

    public LibraryCopy(UUID catalogueItemId, String barcode, String location) {
        this.catalogueItemId = catalogueItemId;
        this.barcode = barcode;
        this.location = location;
    }

    public UUID getCatalogueItemId() { return catalogueItemId; }
    public String getBarcode() { return barcode; }
    public String getLocation() { return location; }
    public LibraryCopyStatus getStatus() { return status; }
    public void changeStatus(LibraryCopyStatus status) { this.status = status; }
}
