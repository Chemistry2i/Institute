package com.server.TIMS.library.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "library_policies")
public class LibraryPolicy extends InstitutionScopedEntity {
    @Column(name = "loan_days", nullable = false)
    private int loanDays = 14;

    @Column(name = "max_renewals", nullable = false)
    private int maxRenewals = 1;

    @Column(name = "hold_pickup_hours", nullable = false)
    private int holdPickupHours = 48;

    @Column(name = "reservation_expiry_days", nullable = false)
    private int reservationExpiryDays = 7;

    @Column(name = "due_reminder_days", nullable = false)
    private int dueReminderDays = 3;

    @Column(name = "first_overdue_notice_days", nullable = false)
    private int firstOverdueNoticeDays = 1;

    @Column(name = "second_overdue_notice_days", nullable = false)
    private int secondOverdueNoticeDays = 7;

    @Column(name = "final_overdue_notice_days", nullable = false)
    private int finalOverdueNoticeDays = 30;

    @Column(name = "fine_grace_days", nullable = false)
    private int fineGraceDays;

    @Column(name = "fine_per_day", nullable = false, precision = 19, scale = 4)
    private BigDecimal finePerDay = BigDecimal.ZERO;

    @Column(name = "fine_cap", precision = 19, scale = 4)
    private BigDecimal fineCap;

    @Column(name = "fine_currency", nullable = false, length = 3)
    private String fineCurrency;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public LibraryPolicy() {}

    public void update(int loanDays, int maxRenewals, int holdPickupHours, int reservationExpiryDays,
                       int dueReminderDays, int firstOverdueNoticeDays, int secondOverdueNoticeDays,
                       int finalOverdueNoticeDays, int fineGraceDays, BigDecimal finePerDay,
                       BigDecimal fineCap, String fineCurrency) {
        this.loanDays = loanDays;
        this.maxRenewals = maxRenewals;
        this.holdPickupHours = holdPickupHours;
        this.reservationExpiryDays = reservationExpiryDays;
        this.dueReminderDays = dueReminderDays;
        this.firstOverdueNoticeDays = firstOverdueNoticeDays;
        this.secondOverdueNoticeDays = secondOverdueNoticeDays;
        this.finalOverdueNoticeDays = finalOverdueNoticeDays;
        this.fineGraceDays = fineGraceDays;
        this.finePerDay = finePerDay;
        this.fineCap = fineCap;
        this.fineCurrency = fineCurrency;
        this.updatedAt = Instant.now();
    }

    public int getLoanDays() { return loanDays; }
    public int getMaxRenewals() { return maxRenewals; }
    public int getHoldPickupHours() { return holdPickupHours; }
    public int getReservationExpiryDays() { return reservationExpiryDays; }
    public int getDueReminderDays() { return dueReminderDays; }
    public int getFirstOverdueNoticeDays() { return firstOverdueNoticeDays; }
    public int getSecondOverdueNoticeDays() { return secondOverdueNoticeDays; }
    public int getFinalOverdueNoticeDays() { return finalOverdueNoticeDays; }
    public int getFineGraceDays() { return fineGraceDays; }
    public BigDecimal getFinePerDay() { return finePerDay; }
    public BigDecimal getFineCap() { return fineCap; }
    public String getFineCurrency() { return fineCurrency; }
    public Instant getUpdatedAt() { return updatedAt; }
}
