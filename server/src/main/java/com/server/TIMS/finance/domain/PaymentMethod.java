package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_methods", uniqueConstraints = @UniqueConstraint(
    name = "uq_payment_methods_code", columnNames = {"institution_id", "code"}))
public class PaymentMethod extends InstitutionScopedEntity {
    @Column(nullable = false, length = 30) private String code;
    @Column(nullable = false, length = 100) private String name;
    @Column(name = "description", length = 500) private String description;
    @Column(name = "channel_type", nullable = false, length = 40) private String channelType;
    @Column(name = "configuration", length = 2000) private String configuration;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "requires_verification", nullable = false) private boolean requiresVerification = true;
    @Column(name = "sort_order") private Integer sortOrder = 0;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    protected PaymentMethod() {}

    public PaymentMethod(String code, String name, String description, String channelType,
                         String configuration, UUID createdBy) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.channelType = channelType;
        this.configuration = configuration;
        this.createdBy = createdBy;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getChannelType() { return channelType; }
    public String getConfiguration() { return configuration; }
    public boolean isActive() { return active; }
    public boolean isRequiresVerification() { return requiresVerification; }
    public Integer getSortOrder() { return sortOrder; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String name, String description, String channelType, String configuration,
                       boolean active, boolean requiresVerification, Integer sortOrder) {
        this.name = name;
        this.description = description;
        this.channelType = channelType;
        this.configuration = configuration;
        this.active = active;
        this.requiresVerification = requiresVerification;
        this.sortOrder = sortOrder;
    }
}