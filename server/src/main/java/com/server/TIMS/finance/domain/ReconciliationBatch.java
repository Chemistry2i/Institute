package com.server.TIMS.finance.domain;
import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;
@Entity @Table(name="reconciliation_batches",uniqueConstraints=@UniqueConstraint(name="uq_reconciliation_batches_idempotency",columnNames={"institution_id","idempotency_key"}))
public class ReconciliationBatch extends InstitutionScopedEntity {
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Column(name="payload_hash",nullable=false,length=64) private String payloadHash;
 @Column(nullable=false,length=3) private String currency;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
 protected ReconciliationBatch(){}
 public ReconciliationBatch(String key,String hash,String currency){this.idempotencyKey=key;this.payloadHash=hash;this.currency=currency;}
 public String getIdempotencyKey(){return idempotencyKey;} public String getPayloadHash(){return payloadHash;} public String getCurrency(){return currency;} public LocalDateTime getCreatedAt(){return createdAt;}
}
