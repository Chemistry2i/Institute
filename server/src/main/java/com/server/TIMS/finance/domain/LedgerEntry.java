package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name="ledger_entries",uniqueConstraints=@UniqueConstraint(name="uq_ledger_source",columnNames={"institution_id","source_type","source_id","entry_type"}))
public class LedgerEntry extends InstitutionScopedEntity {
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Column(nullable=false,length=3) private String currency;
    @Column(nullable=false,precision=19,scale=4) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(name="entry_type",nullable=false,length=30) private LedgerEntryType entryType;
    @Column(name="source_type",nullable=false,length=30) private String sourceType;
    @Column(name="source_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID sourceId;
    @Column(nullable=false,length=240) private String description;
    @Column(name="posted_at",nullable=false) private LocalDateTime postedAt=LocalDateTime.now();
    protected LedgerEntry(){}
    public LedgerEntry(UUID studentId,String currency,BigDecimal amount,LedgerEntryType type,String sourceType,UUID sourceId,String description){
        this.studentId=studentId;this.currency=currency;this.amount=amount;this.entryType=type;this.sourceType=sourceType;this.sourceId=sourceId;this.description=description;
    }
    public UUID getStudentId(){return studentId;} public String getCurrency(){return currency;} public BigDecimal getAmount(){return amount;}
    public LedgerEntryType getEntryType(){return entryType;} public String getSourceType(){return sourceType;} public UUID getSourceId(){return sourceId;}
    public String getDescription(){return description;} public LocalDateTime getPostedAt(){return postedAt;}
}
