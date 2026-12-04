package com.server.TIMS.reports.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.finance.repository.LedgerEntryRepository;
import com.server.TIMS.reports.api.ReportDtos;
import com.server.TIMS.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReportQueryService {
    private final EntityManager entityManager;
    private final InstitutionRepository institutions;
    private final LedgerEntryRepository ledger;
    private final ReportService dashboardReports;

    public ReportQueryService(EntityManager entityManager, InstitutionRepository institutions,
                              LedgerEntryRepository ledger,
                              ReportService dashboardReports) {
        this.entityManager = entityManager;
        this.institutions = institutions;
        this.ledger = ledger;
        this.dashboardReports = dashboardReports;
    }

    @Transactional(readOnly = true)
    public ReportDtos.ReportOptions options() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = institution(institutionId);
        List<ReportDtos.AcademicPeriodOption> periods = entityManager
            .createQuery("select p from AcademicPeriod p where p.institutionId = :institutionId", AcademicPeriod.class)
            .setParameter("institutionId", institutionId).getResultList().stream()
            .sorted(Comparator.comparing(AcademicPeriod::getStartsOn).reversed())
            .map(period -> new ReportDtos.AcademicPeriodOption(period.getId(),
                period.getAcademicYear() + " · " + period.getSemester().name().replace('_', ' ').toLowerCase(Locale.ROOT),
                period.isActive()))
            .toList();
        List<ReportDtos.ProgrammeOption> programmes = entityManager
            .createQuery("select p from Programme p where p.institutionId = :institutionId order by p.name", Programme.class)
            .setParameter("institutionId", institutionId).getResultList().stream()
            .map(programme -> new ReportDtos.ProgrammeOption(programme.getId(), programme.getCode(), programme.getName()))
            .toList();
        List<String> admissionPeriods = entityManager
            .createQuery("select distinct application.intake from AdmissionApplication application "
                + "where application.institutionId = :institutionId order by application.intake", String.class)
            .setParameter("institutionId", institutionId).getResultList();
        ReportDtos.DashboardOptions dashboardOptions = dashboardReports.dashboardOptions();
        return new ReportDtos.ReportOptions(institution.getName(), institution.getTimezone(),
            dashboardOptions.defaultCurrency(), periods, dashboardOptions.currencies(), programmes, admissionPeriods);
    }

    @Transactional(readOnly = true)
    public ReportDtos.ReportData report(ReportDtos.ReportType type, ReportDtos.ReportFilter filters) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = institution(institutionId);
        ReportDtos.ReportFilter requested = filters == null
            ? new ReportDtos.ReportFilter(null, null, null, null, null, null)
            : filters;
        String currency = type == ReportDtos.ReportType.FINANCE
            ? requested.currency() == null || requested.currency().isBlank()
                ? institution.getCurrency() : requested.currency().trim().toUpperCase(Locale.ROOT)
            : null;
        ReportDtos.ReportFilter selected = new ReportDtos.ReportFilter(requested.academicPeriodId(),
            requested.programmeId(), currency, blankToNull(requested.intake()), requested.from(), requested.to());
        validateFilters(institutionId, selected, type);
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("institutionId", institutionId);
        List<ReportDtos.ReportRow> rows = new ArrayList<>();
        List<ReportDtos.ReportRow> gradeDistribution = new ArrayList<>();
        long sourceCount;
        long passed = 0;
        long failed = 0;
        BigDecimal amountTotal = BigDecimal.ZERO;
        BigDecimal sourceAmountTotal = BigDecimal.ZERO;
        BigDecimal ledgerBalance = BigDecimal.ZERO;
        String title;

        switch (type) {
            case FINANCE -> {
                title = "Finance totals";
                parameters.put("currency", selected.currency());
                parameters.put("periodId", selected.academicPeriodId());
                parameters.put("dateFrom", localDateTime(selected.from()));
                parameters.put("dateTo", endExclusive(selected.to()));
                List<Object[]> grouped = query("""
                    select invoice.status, count(invoice), sum(invoice.totalAmount)
                    from Invoice invoice
                    where invoice.institutionId = :institutionId
                      and invoice.currency = :currency
                      and (:periodId is null or invoice.academicPeriodId = :periodId)
                      and (:dateFrom is null or invoice.postedAt >= :dateFrom)
                      and (:dateTo is null or invoice.postedAt < :dateTo)
                    group by invoice.status
                    """, parameters);
                for (Object[] row : grouped) {
                    BigDecimal amount = Objects.requireNonNullElse((BigDecimal) row[2], BigDecimal.ZERO);
                    rows.add(new ReportDtos.ReportRow(String.valueOf(row[0]), number(row[1]), amount));
                    amountTotal = amountTotal.add(amount);
                }
                sourceCount = scalarLong("""
                    select count(invoice) from Invoice invoice
                    where invoice.institutionId = :institutionId and invoice.currency = :currency
                      and (:periodId is null or invoice.academicPeriodId = :periodId)
                      and (:dateFrom is null or invoice.postedAt >= :dateFrom)
                      and (:dateTo is null or invoice.postedAt < :dateTo)
                    """, parameters);
                sourceAmountTotal = Objects.requireNonNullElse(scalarAmount("""
                    select sum(invoice.totalAmount) from Invoice invoice
                    where invoice.institutionId = :institutionId and invoice.currency = :currency
                      and (:periodId is null or invoice.academicPeriodId = :periodId)
                      and (:dateFrom is null or invoice.postedAt >= :dateFrom)
                      and (:dateTo is null or invoice.postedAt < :dateTo)
                    """, parameters), BigDecimal.ZERO);
                ledgerBalance = ledger.dashboardBalance(institutionId, selected.currency());
            }
            case ACADEMIC_OUTCOMES -> {
                title = "Academic outcomes";
                parameters.put("periodId", selected.academicPeriodId());
                parameters.put("programmeId", selected.programmeId());
                parameters.put("dateFrom", localDateTime(selected.from()));
                parameters.put("dateTo", endExclusive(selected.to()));
                List<Object[]> grouped = query("""
                    select result.status, count(result)
                    from CourseResult result, CourseOffering offering
                    where result.institutionId = :institutionId and offering.institutionId = :institutionId
                      and result.offeringId = offering.id
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:dateFrom is null or result.publishedAt >= :dateFrom)
                      and (:dateTo is null or result.publishedAt < :dateTo)
                    group by result.status
                    """, parameters);
                addCountRows(rows, grouped);
                addCountRows(gradeDistribution, query("""
                    select result.grade, count(result)
                    from CourseResult result, CourseOffering offering
                    where result.institutionId = :institutionId and offering.institutionId = :institutionId
                      and result.offeringId = offering.id
                      and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:dateFrom is null or result.publishedAt >= :dateFrom)
                      and (:dateTo is null or result.publishedAt < :dateTo)
                    group by result.grade
                    """, parameters));
                Object[] passTotals = queryOne("""
                    select sum(case when result.passStatus = true then 1 else 0 end),
                           sum(case when result.passStatus = false then 1 else 0 end)
                    from CourseResult result, CourseOffering offering
                    where result.institutionId = :institutionId and offering.institutionId = :institutionId
                      and result.offeringId = offering.id and result.status = com.server.TIMS.examinations.domain.ResultStatus.PUBLISHED
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:dateFrom is null or result.publishedAt >= :dateFrom)
                      and (:dateTo is null or result.publishedAt < :dateTo)
                    """, parameters);
                passed = nullableNumber(passTotals[0]);
                failed = nullableNumber(passTotals[1]);
                sourceCount = scalarLong("""
                    select count(result)
                    from CourseResult result, CourseOffering offering
                    where result.institutionId = :institutionId and offering.institutionId = :institutionId
                      and result.offeringId = offering.id
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:dateFrom is null or result.publishedAt >= :dateFrom)
                      and (:dateTo is null or result.publishedAt < :dateTo)
                    """, parameters);
            }
            case REGISTRATION -> {
                title = "Registration";
                parameters.put("periodId", selected.academicPeriodId());
                parameters.put("programmeId", selected.programmeId());
                List<Object[]> grouped = query("""
                    select registration.status, count(registration)
                    from CourseRegistration registration, CourseUnit unit
                    where registration.institutionId = :institutionId and unit.institutionId = :institutionId
                      and registration.courseUnitId = unit.id
                      and (:periodId is null or registration.academicPeriodId = :periodId)
                      and (:programmeId is null or unit.programmeId = :programmeId)
                    group by registration.status
                    """, parameters);
                addCountRows(rows, grouped);
                sourceCount = scalarLong("""
                    select count(registration)
                    from CourseRegistration registration, CourseUnit unit
                    where registration.institutionId = :institutionId and unit.institutionId = :institutionId
                      and registration.courseUnitId = unit.id
                      and (:periodId is null or registration.academicPeriodId = :periodId)
                      and (:programmeId is null or unit.programmeId = :programmeId)
                    """, parameters);
            }
            case ATTENDANCE -> {
                title = "Attendance";
                parameters.put("periodId", selected.academicPeriodId());
                parameters.put("programmeId", selected.programmeId());
                parameters.put("fromDate", selected.from());
                parameters.put("toDate", selected.to());
                List<Object[]> grouped = query("""
                    select record.status, count(record)
                    from AttendanceRecord record, TeachingSession session, CourseOffering offering
                    where record.institutionId = :institutionId and session.institutionId = :institutionId
                      and offering.institutionId = :institutionId
                      and record.teachingSessionId = session.id and session.offeringId = offering.id
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:fromDate is null or session.sessionDate >= :fromDate)
                      and (:toDate is null or session.sessionDate <= :toDate)
                    group by record.status
                    """, parameters);
                addCountRows(rows, grouped);
                sourceCount = scalarLong("""
                    select count(record)
                    from AttendanceRecord record, TeachingSession session, CourseOffering offering
                    where record.institutionId = :institutionId and session.institutionId = :institutionId
                      and offering.institutionId = :institutionId
                      and record.teachingSessionId = session.id and session.offeringId = offering.id
                      and (:periodId is null or offering.academicPeriodId = :periodId)
                      and (:programmeId is null or offering.programmeId = :programmeId)
                      and (:fromDate is null or session.sessionDate >= :fromDate)
                      and (:toDate is null or session.sessionDate <= :toDate)
                    """, parameters);
            }
            case ADMISSIONS -> {
                title = "Admissions";
                parameters.put("intake", blankToNull(selected.intake()));
                parameters.put("programmeId", selected.programmeId());
                parameters.put("dateFrom", instant(selected.from(), institution.getTimezone()));
                parameters.put("dateTo", endExclusiveInstant(selected.to(), institution.getTimezone()));
                List<Object[]> grouped = query("""
                    select application.stage, count(distinct application.id)
                    from AdmissionApplication application left join application.choices choice
                    where application.institutionId = :institutionId
                      and (:intake is null or application.intake = :intake)
                      and (:programmeId is null or choice.programme.id = :programmeId)
                      and (:dateFrom is null or application.createdAt >= :dateFrom)
                      and (:dateTo is null or application.createdAt < :dateTo)
                    group by application.stage
                    """, parameters);
                addCountRows(rows, grouped);
                sourceCount = scalarLong("""
                    select count(distinct application.id)
                    from AdmissionApplication application left join application.choices choice
                    where application.institutionId = :institutionId
                      and (:intake is null or application.intake = :intake)
                      and (:programmeId is null or choice.programme.id = :programmeId)
                      and (:dateFrom is null or application.createdAt >= :dateFrom)
                      and (:dateTo is null or application.createdAt < :dateTo)
                    """, parameters);
            }
            case STAFF_WORKLOAD -> {
                title = "Staff and workload";
                parameters.put("periodId", selected.academicPeriodId());
                parameters.put("fromDate", selected.from());
                parameters.put("toDate", selected.to());
                List<Object[]> staffRows = query("""
                    select profile.employmentStatus, count(profile)
                    from StaffProfile profile
                    where profile.institutionId = :institutionId
                      and (:periodId is null or exists (
                          select assignment.id from StaffWorkloadAssignment assignment
                          where assignment.institutionId = :institutionId
                            and assignment.accountId = profile.accountId
                            and assignment.academicPeriodId = :periodId
                            and (:fromDate is null or assignment.startsOn >= :fromDate)
                            and (:toDate is null or assignment.startsOn <= :toDate)
                      ))
                      and (:fromDate is null or profile.startDate >= :fromDate)
                      and (:toDate is null or profile.startDate <= :toDate)
                    group by profile.employmentStatus
                    """, parameters);
                addCountRows(rows, staffRows);
                List<Object[]> workloadRows = query("""
                    select case when assignment.active = true then 'ACTIVE_ASSIGNMENT' else 'INACTIVE_ASSIGNMENT' end,
                           count(assignment), sum(assignment.workloadHours)
                    from StaffWorkloadAssignment assignment
                    where assignment.institutionId = :institutionId
                      and (:periodId is null or assignment.academicPeriodId = :periodId)
                      and (:fromDate is null or assignment.startsOn >= :fromDate)
                      and (:toDate is null or assignment.startsOn <= :toDate)
                    group by assignment.active
                    """, parameters);
                for (Object[] row : workloadRows) {
                    BigDecimal hours = Objects.requireNonNullElse((BigDecimal) row[2], BigDecimal.ZERO);
                    rows.add(new ReportDtos.ReportRow(String.valueOf(row[0]), number(row[1]),
                        hours));
                    amountTotal = amountTotal.add(hours);
                }
                sourceCount = scalarLong("""
                    select count(profile) from StaffProfile profile
                    where profile.institutionId = :institutionId
                      and (:periodId is null or exists (
                          select assignment.id from StaffWorkloadAssignment assignment
                          where assignment.institutionId = :institutionId
                            and assignment.accountId = profile.accountId
                            and assignment.academicPeriodId = :periodId
                            and (:fromDate is null or assignment.startsOn >= :fromDate)
                            and (:toDate is null or assignment.startsOn <= :toDate)
                      ))
                      and (:fromDate is null or profile.startDate >= :fromDate)
                      and (:toDate is null or profile.startDate <= :toDate)
                    """, parameters) + scalarLong("""
                    select count(assignment) from StaffWorkloadAssignment assignment
                    where assignment.institutionId = :institutionId
                      and (:periodId is null or assignment.academicPeriodId = :periodId)
                      and (:fromDate is null or assignment.startsOn >= :fromDate)
                      and (:toDate is null or assignment.startsOn <= :toDate)
                    """, parameters);
                sourceAmountTotal = Objects.requireNonNullElse(scalarAmount("""
                    select sum(assignment.workloadHours) from StaffWorkloadAssignment assignment
                    where assignment.institutionId = :institutionId
                      and (:periodId is null or assignment.academicPeriodId = :periodId)
                      and (:fromDate is null or assignment.startsOn >= :fromDate)
                      and (:toDate is null or assignment.startsOn <= :toDate)
                    """, parameters), BigDecimal.ZERO);
            }
            case LIBRARY_CLEARANCE -> {
                title = "Library and clearance";
                parameters.put("today", LocalDate.now(ZoneId.of(institution.getTimezone())));
                parameters.put("dateFrom", instant(selected.from(), institution.getTimezone()));
                parameters.put("dateTo", endExclusiveInstant(selected.to(), institution.getTimezone()));
                List<Object[]> loans = query("""
                    select case when loan.returnedAt is not null then 'RETURNED'
                                when loan.dueOn < :today then 'OVERDUE' else 'ON_LOAN' end,
                           count(loan)
                    from LibraryLoan loan
                    where loan.institutionId = :institutionId
                      and (:dateFrom is null or loan.issuedAt >= :dateFrom)
                      and (:dateTo is null or loan.issuedAt < :dateTo)
                    group by case when loan.returnedAt is not null then 'RETURNED'
                                  when loan.dueOn < :today then 'OVERDUE' else 'ON_LOAN' end
                    """, parameters);
                addCountRows(rows, loans);
                List<Object[]> clearances = query("""
                    select concat('CLEARANCE_', clearance.status), count(clearance)
                    from LibraryClearance clearance
                    where clearance.institutionId = :institutionId
                      and (:dateFrom is null or clearance.checkedAt >= :dateFrom)
                      and (:dateTo is null or clearance.checkedAt < :dateTo)
                    group by clearance.status
                    """, parameters);
                addCountRows(rows, clearances);
                sourceCount = scalarLong("""
                    select count(loan) from LibraryLoan loan
                    where loan.institutionId = :institutionId
                      and (:dateFrom is null or loan.issuedAt >= :dateFrom)
                      and (:dateTo is null or loan.issuedAt < :dateTo)
                    """, parameters) + scalarLong("""
                    select count(clearance) from LibraryClearance clearance
                    where clearance.institutionId = :institutionId
                      and (:dateFrom is null or clearance.checkedAt >= :dateFrom)
                      and (:dateTo is null or clearance.checkedAt < :dateTo)
                    """, parameters);
            }
            default -> throw new IllegalArgumentException("Unsupported report type");
        }

        long reportedCount = totalCount(rows);
        boolean hasAmountReconciliation = type == ReportDtos.ReportType.FINANCE
            || type == ReportDtos.ReportType.STAFF_WORKLOAD;
        boolean reconciled = sourceCount == reportedCount
            && (!hasAmountReconciliation || sourceAmountTotal.compareTo(amountTotal) == 0);
        return new ReportDtos.ReportData(type, title, selected, institution.getName(),
            selected.currency() == null ? institution.getCurrency() : selected.currency(),
            List.copyOf(rows), List.copyOf(gradeDistribution), sourceCount, reportedCount, amountTotal,
            sourceAmountTotal, ledgerBalance, passed, failed, reconciled, Instant.now());
    }

    private Institution institution(UUID institutionId) {
        return institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
    }

    private void validateFilters(UUID institutionId, ReportDtos.ReportFilter filters, ReportDtos.ReportType type) {
        boolean periodSupported = type == ReportDtos.ReportType.FINANCE
            || type == ReportDtos.ReportType.ACADEMIC_OUTCOMES
            || type == ReportDtos.ReportType.REGISTRATION
            || type == ReportDtos.ReportType.ATTENDANCE
            || type == ReportDtos.ReportType.STAFF_WORKLOAD;
        boolean programmeSupported = type == ReportDtos.ReportType.ACADEMIC_OUTCOMES
            || type == ReportDtos.ReportType.REGISTRATION
            || type == ReportDtos.ReportType.ATTENDANCE
            || type == ReportDtos.ReportType.ADMISSIONS;
        boolean datesSupported = type != ReportDtos.ReportType.REGISTRATION;
        if ((!periodSupported && filters.academicPeriodId() != null)
            || (!programmeSupported && filters.programmeId() != null)
            || (type != ReportDtos.ReportType.FINANCE && filters.currency() != null)
            || (type != ReportDtos.ReportType.ADMISSIONS && filters.intake() != null)
            || (!datesSupported && (filters.from() != null || filters.to() != null))) {
            throw new IllegalArgumentException("One or more selected filters are not supported by this report");
        }
        if (filters.from() != null && filters.to() != null && filters.from().isAfter(filters.to())) {
            throw new IllegalArgumentException("The report start date must be on or before the end date");
        }
        if (filters.academicPeriodId() != null && entityManager.createQuery(
            "select count(p) from AcademicPeriod p where p.id = :id and p.institutionId = :institutionId", Long.class)
            .setParameter("id", filters.academicPeriodId()).setParameter("institutionId", institutionId).getSingleResult() == 0) {
            throw new IllegalArgumentException("Academic period is not available in the current institution");
        }
        if (filters.programmeId() != null && entityManager.createQuery(
            "select count(p) from Programme p where p.id = :id and p.institutionId = :institutionId", Long.class)
            .setParameter("id", filters.programmeId()).setParameter("institutionId", institutionId).getSingleResult() == 0) {
            throw new IllegalArgumentException("Programme is not available in the current institution");
        }
        if (filters.currency() != null && !filters.currency().isBlank()
            && !filters.currency().trim().toUpperCase(Locale.ROOT).matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter ISO code");
        }
        if (type == ReportDtos.ReportType.FINANCE
            && !dashboardReports.dashboardOptions().currencies().contains(filters.currency())) {
            throw new IllegalArgumentException("Currency is not available in the current institution");
        }
        if (filters.intake() != null && filters.intake().length() > 80) {
            throw new IllegalArgumentException("Intake must be 80 characters or fewer");
        }
    }

    private List<Object[]> query(String jpql, Map<String, Object> parameters) {
        TypedQuery<Object[]> query = entityManager.createQuery(jpql, Object[].class);
        bindParameters(query, parameters);
        return query.getResultList();
    }

    private Object[] queryOne(String jpql, Map<String, Object> parameters) {
        return query(jpql, parameters).get(0);
    }

    private long scalarLong(String jpql, Map<String, Object> parameters) {
        Query query = entityManager.createQuery(jpql);
        bindParameters(query, parameters);
        return number(query.getSingleResult());
    }

    private BigDecimal scalarAmount(String jpql, Map<String, Object> parameters) {
        Query query = entityManager.createQuery(jpql);
        bindParameters(query, parameters);
        return (BigDecimal) query.getSingleResult();
    }

    private void bindParameters(Query query, Map<String, Object> parameters) {
        parameters.forEach((name, value) -> {
            if (query.getParameters().stream().anyMatch(parameter -> name.equals(parameter.getName()))) {
                query.setParameter(name, value);
            }
        });
    }

    private void addCountRows(List<ReportDtos.ReportRow> rows, List<Object[]> grouped) {
        for (Object[] row : grouped) {
            rows.add(new ReportDtos.ReportRow(String.valueOf(row[0]), number(row[1]), null));
        }
    }

    private long totalCount(List<ReportDtos.ReportRow> rows) {
        return rows.stream().mapToLong(ReportDtos.ReportRow::count).sum();
    }

    private long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }

    private long nullableNumber(Object value) {
        return value == null ? 0 : number(value);
    }

    private LocalDateTime localDateTime(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    private LocalDateTime endExclusive(LocalDate date) {
        return date == null ? null : date.plusDays(1).atStartOfDay();
    }

    private Instant instant(LocalDate date, String timezone) {
        return date == null ? null : date.atStartOfDay(ZoneId.of(timezone)).toInstant();
    }

    private Instant endExclusiveInstant(LocalDate date, String timezone) {
        return date == null ? null : date.plusDays(1).atStartOfDay(ZoneId.of(timezone)).toInstant();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
