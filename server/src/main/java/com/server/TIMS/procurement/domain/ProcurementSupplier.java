package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "procurement_suppliers")
public class ProcurementSupplier extends InstitutionScopedEntity {
    public enum Status { PENDING_REVIEW, ACTIVE, SUSPENDED, INACTIVE }

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "registration_number", length = 80)
    private String registrationNumber;

    @Column(name = "tax_number", length = 80)
    private String taxNumber;

    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;

    @Column(nullable = false, length = 180)
    private String email;

    @Column(nullable = false, length = 40)
    private String phone;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(name = "compliance_expires_on")
    private LocalDate complianceExpiresOn;

    @Column(nullable = false, length = 1200)
    private String notes = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING_REVIEW;

    protected ProcurementSupplier() { }

    public ProcurementSupplier(String name, String registrationNumber, String taxNumber, String contactName,
                               String email, String phone, String address, LocalDate complianceExpiresOn,
                               String notes) {
        update(name, registrationNumber, taxNumber, contactName, email, phone, address,
            complianceExpiresOn, notes);
    }

    public void update(String name, String registrationNumber, String taxNumber, String contactName,
                       String email, String phone, String address, LocalDate complianceExpiresOn, String notes) {
        this.name = name;
        this.registrationNumber = registrationNumber;
        this.taxNumber = taxNumber;
        this.contactName = contactName;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.complianceExpiresOn = complianceExpiresOn;
        this.notes = notes;
    }

    public void setStatus(Status status) { this.status = status; }
    public String getName() { return name; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getTaxNumber() { return taxNumber; }
    public String getContactName() { return contactName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public LocalDate getComplianceExpiresOn() { return complianceExpiresOn; }
    public String getNotes() { return notes; }
    public Status getStatus() { return status; }
}
