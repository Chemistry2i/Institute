package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

@Entity @Table(name="invoices",uniqueConstraints=@UniqueConstraint(name="uq_invoices_number",columnNames={"institution_id","invoice_number"}))
public class Invoice extends InstitutionScopedEntity {
    @Column(name="invoice_number",nullable=false,length=40) private String invoiceNumber;
    @Column(name="student_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID studentId;
    @Column(name="academic_period_id",nullable=false,length=36) @JdbcTypeCode(SqlTypes.CHAR) private UUID academicPeriodId;
    @Column(nullable=false,length=3) private String currency;
    @Column(name="total_amount",nullable=false,precision=19,scale=4) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private InvoiceStatus status=InvoiceStatus.DRAFT;
    @Column(name="due_on",nullable=false) private LocalDate dueOn;
    @Column(name="posted_at") private LocalDateTime postedAt;
    protected Invoice(){}
    public Invoice(String number,UUID studentId,UUID periodId,String currency,BigDecimal total,LocalDate dueOn){this.invoiceNumber=number;this.studentId=studentId;this.academicPeriodId=periodId;this.currency=currency;this.totalAmount=total;this.dueOn=dueOn;}
    public String getInvoiceNumber(){return invoiceNumber;} public UUID getStudentId(){return studentId;} public UUID getAcademicPeriodId(){return academicPeriodId;}
    public String getCurrency(){return currency;} public BigDecimal getTotalAmount(){return totalAmount;} public InvoiceStatus getStatus(){return status;} public LocalDate getDueOn(){return dueOn;}
    public void post(){if(status!=InvoiceStatus.DRAFT)throw new IllegalArgumentException("Only a draft invoice can be posted");status=InvoiceStatus.POSTED;postedAt=LocalDateTime.now();}
}
