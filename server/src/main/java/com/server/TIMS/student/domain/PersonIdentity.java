package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "person_identities")
public class PersonIdentity extends InstitutionScopedEntity {
    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;
    @Column(name = "middle_name", length = 80)
    private String middleName;
    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;
    @Column(nullable = false, length = 180)
    private String email;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected PersonIdentity() {}

    public PersonIdentity(UUID id, String firstName, String middleName, String lastName, String email) {
        super(id);
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.email = email;
    }

    public UUID getPersonId() { return getId(); }
}
