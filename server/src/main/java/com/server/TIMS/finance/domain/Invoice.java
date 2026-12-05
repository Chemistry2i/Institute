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
    @Column(name="functional_currency",nullable=false,length=3) private String functionalCurrency="UGX";
    @Column(name="functional_exchange_rate",precision=20,scale=10) private BigDecimal functionalExchangeRate;
    protected Invoice(){}
    public Invoice(String number,UUID studentId,UUID periodId,String currency,BigDecimal total,LocalDate dueOn){this.invoiceNumber=number;this.studentId=studentId;this.academicPeriodId=periodId;this.currency=currency;this.totalAmount=total;this.dueOn=dueOn;}
    public String getInvoiceNumber(){return invoiceNumber;} public UUID getStudentId(){return studentId;} public UUID getAcademicPeriodId(){return academicPeriodId;}
    public String getCurrency(){return currency;} public BigDecimal getTotalAmount(){return totalAmount;} public InvoiceStatus getStatus(){return status;} public LocalDate getDueOn(){return dueOn;}
    public String getFunctionalCurrency(){return functionalCurrency;} public BigDecimal getFunctionalExchangeRate(){return functionalExchangeRate;}
    public void post(){if(status!=InvoiceStatus.DRAFT)throw new IllegalArgumentException("Only a draft invoice can be posted");status=InvoiceStatus.POSTED;postedAt=LocalDateTime.now();}
    public void captureFunctionalExchangeRate(String functionalCurrency,BigDecimal rate){
        if(status!=InvoiceStatus.DRAFT)throw new IllegalStateException("Functional value must be captured before posting");
        if(rate==null||rate.signum()<=0)throw new IllegalArgumentException("A positive functional currency rate is required");
        this.functionalCurrency=functionalCurrency;
        this.functionalExchangeRate=rate;
    }
    public void adjustTotal(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Adjustment amount is required");
        BigDecimal adjusted = totalAmount.add(amount);
        if (adjusted.signum() < 0) throw new IllegalArgumentException("The invoice adjustment would create a negative balance");
        totalAmount = adjusted;
    }
}
