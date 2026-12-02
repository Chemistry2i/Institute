package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name="fee_schedule_items")
public class FeeScheduleItem extends InstitutionScopedEntity {
    @Column(name="fee_schedule_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID feeScheduleId;
    @Column(nullable=false,length=30) private String code;
    @Column(nullable=false,length=180) private String description;
    @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
    protected FeeScheduleItem(){}
    public FeeScheduleItem(UUID feeScheduleId,String code,String description,BigDecimal amount){this.feeScheduleId=feeScheduleId;this.code=code;this.description=description;this.amount=amount;}
    public UUID getFeeScheduleId(){return feeScheduleId;} public String getCode(){return code;} public String getDescription(){return description;} public BigDecimal getAmount(){return amount;}
}
