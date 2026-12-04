package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "fee_categories")
public class FeeCategory extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 300)
    private String description;

    @Column(nullable = false)
    private boolean compulsory = true;

    @Column(nullable = false)
    private boolean recurring = true;

    @Column(nullable = false)
    private boolean active = true;

    protected FeeCategory() {}

    public FeeCategory(String code, String name, String description, boolean compulsory, boolean recurring) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.compulsory = compulsory;
        this.recurring = recurring;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isCompulsory() { return compulsory; }
    public boolean isRecurring() { return recurring; }
    public boolean isActive() { return active; }
}
