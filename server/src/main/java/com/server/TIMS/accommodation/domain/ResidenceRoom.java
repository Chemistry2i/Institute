package com.server.TIMS.accommodation.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "residence_rooms", uniqueConstraints = @UniqueConstraint(
    name = "uq_residence_rooms_number", columnNames = {"institution_id", "residence_id", "room_number"}))
public class ResidenceRoom extends InstitutionScopedEntity {
    @Column(name = "residence_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID residenceId;
    @Column(name = "room_number", nullable = false, length = 30)
    private String roomNumber;
    @Column(name = "room_type", nullable = false, length = 40)
    private String roomType;
    @Column(nullable = false)
    private int capacity;
    @Column(name = "fee_per_period", nullable = false, precision = 19, scale = 2)
    private java.math.BigDecimal feePerPeriod;
    @Column(nullable = false, length = 3)
    private String currency;
    @Column(nullable = false)
    private boolean active = true;

    protected ResidenceRoom() {}

    public ResidenceRoom(UUID residenceId, String roomNumber, String roomType, int capacity,
                         java.math.BigDecimal feePerPeriod, String currency) {
        this.residenceId = residenceId;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.capacity = capacity;
        this.feePerPeriod = feePerPeriod;
        this.currency = currency;
    }

    public UUID getResidenceId() { return residenceId; }
    public String getRoomNumber() { return roomNumber; }
    public String getRoomType() { return roomType; }
    public int getCapacity() { return capacity; }
    public java.math.BigDecimal getFeePerPeriod() { return feePerPeriod; }
    public String getCurrency() { return currency; }
    public boolean isActive() { return active; }
    public void update(String roomNumber, String roomType, int capacity,
                       java.math.BigDecimal feePerPeriod, String currency, boolean active) {
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.capacity = capacity;
        this.feePerPeriod = feePerPeriod;
        this.currency = currency;
        this.active = active;
    }
}
