package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "internship_hosts", uniqueConstraints = @UniqueConstraint(
    name = "uq_internship_hosts_code", columnNames = {"institution_id", "code"}))
public class InternshipHost extends InstitutionScopedEntity {
    @Column(nullable = false, length = 30)
    private String code;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, length = 300)
    private String address;
    @Column(name = "contact_name", nullable = false, length = 120)
    private String contactName;
    @Column(name = "contact_email", nullable = false, length = 180)
    private String contactEmail;
    @Column(name = "contact_phone", length = 40)
    private String contactPhone;
    @Column(nullable = false)
    private boolean active = true;

    protected InternshipHost() {}

    public InternshipHost(String code, String name, String address, String contactName,
                          String contactEmail, String contactPhone) {
        this.code = code;
        this.name = name;
        this.address = address;
        this.contactName = contactName;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getContactName() { return contactName; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public boolean isActive() { return active; }

    public void update(String name, String address, String contactName, String contactEmail,
                       String contactPhone, boolean active) {
        this.name = name;
        this.address = address;
        this.contactName = contactName;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
        this.active = active;
    }
}
