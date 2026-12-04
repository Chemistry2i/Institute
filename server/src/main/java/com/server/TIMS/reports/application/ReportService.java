package com.server.TIMS.reports.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.LedgerEntryRepository;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.examinations.repository.CourseResultRepository;
import com.server.TIMS.examinations.domain.ResultStatus;
import com.server.TIMS.reports.api.ReportDtos;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

@Service
public class ReportService {
    private final StudentRepository students;
    private final AdmissionApplicationRepository applications;
    private final InvoiceRepository invoices;
    private final LedgerEntryRepository ledger;
    private final LibraryLoanRepository loans;
    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final CourseRegistrationRepository registrations;
    private final CourseResultRepository courseResults;
    private final StudentStatusHistoryRepository studentStatusHistory;
    private final AuditEventRepository auditEvents;
    private final AcademicPeriodRepository academicPeriods;
    private final InstitutionRepository institutions;

    public ReportService(StudentRepository students, AdmissionApplicationRepository applications,
                         InvoiceRepository invoices, LedgerEntryRepository ledger, LibraryLoanRepository loans,
                         NotificationRepository notifications, UserAccountRepository users,
                         CourseRegistrationRepository registrations, CourseResultRepository courseResults,
                         StudentStatusHistoryRepository studentStatusHistory, AuditEventRepository auditEvents,
                         AcademicPeriodRepository academicPeriods, InstitutionRepository institutions) {
        this.students = students;
        this.applications = applications;
        this.invoices = invoices;
        this.ledger = ledger;
        this.loans = loans;
        this.notifications = notifications;
        this.users = users;
        this.registrations = registrations;
        this.courseResults = courseResults;
        this.studentStatusHistory = studentStatusHistory;
        this.auditEvents = auditEvents;
        this.academicPeriods = academicPeriods;
        this.institutions = institutions;
    }

    @Transactional(readOnly = true)
    public ReportDtos.DashboardOptions dashboardOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
        List<ReportDtos.AcademicPeriodOption> periods = academicPeriods.findAllByInstitutionId(institutionId).stream()
            .sorted(Comparator.comparing(AcademicPeriod::getStartsOn).reversed())
            .map(period -> new ReportDtos.AcademicPeriodOption(period.getId(),
                period.getAcademicYear() + " · " + period.getSemester().name().replace('_', ' ').toLowerCase(Locale.ROOT),
                period.isActive()))
            .toList();
        TreeSet<String> currencies = new TreeSet<>(invoices.currenciesByInstitutionId(institutionId));
        ledger.dashboardBalances(institutionId).stream()
            .map(LedgerEntryRepository.CurrencyBalance::getCurrency)
            .forEach(currencies::add);
        currencies.add(institution.getCurrency());
        return new ReportDtos.DashboardOptions(institutionId, institution.getName(), institution.getCode(),
            institution.getCurrency(), periods, List.copyOf(currencies));
    }

    @Transactional(readOnly = true)
    public ReportDtos.Summary summary(UUID academicPeriodId, String requestedCurrency) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
        if (academicPeriodId != null && academicPeriods.findByIdAndInstitutionId(academicPeriodId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Academic period is not available in the current institution");
        }
        String currency = requestedCurrency == null || requestedCurrency.isBlank()
            ? institution.getCurrency() : requestedCurrency.trim().toUpperCase(Locale.ROOT);
        if (!currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("Currency must be a three-letter ISO code");
        Map<String, Long> admissions = new LinkedHashMap<>();
        for (AdmissionStage stage : AdmissionStage.values()) {
            admissions.put(stage.name(), applications.countByInstitutionIdAndStage(institutionId, stage));
        }
        long registeredStudents = registrations.countDistinctStudents(
            institutionId, academicPeriodId, RegistrationStatus.REGISTERED);
        long publishedResults = courseResults.countByAcademicPeriodAndStatus(
            institutionId, academicPeriodId, ResultStatus.PUBLISHED);
        ZoneId reportZone = ZoneId.of(institution.getTimezone());
        List<ReportDtos.FacultyTotal> facultyTotals = students.facultyTotals(
                institutionId, academicPeriodId, RegistrationStatus.REGISTERED).stream()
            .map(row -> new ReportDtos.FacultyTotal(row.getFaculty(), row.getStudents()))
            .toList();
        Instant periodEnd = Instant.now();
        Instant currentPeriodStart = periodEnd.minus(Duration.ofDays(30));
        Instant previousPeriodStart = periodEnd.minus(Duration.ofDays(60));
        LocalDateTime localPeriodEnd = LocalDateTime.ofInstant(periodEnd, reportZone);
        LocalDateTime localCurrentPeriodStart = LocalDateTime.ofInstant(currentPeriodStart, reportZone);
        LocalDateTime localPreviousPeriodStart = LocalDateTime.ofInstant(previousPeriodStart, reportZone);
        long studentsCreatedCurrent = studentStatusHistory
            .countByInstitutionIdAndPreviousStatusIsNullAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, localCurrentPeriodStart, localPeriodEnd);
        long studentsCreatedPrevious = studentStatusHistory
            .countByInstitutionIdAndPreviousStatusIsNullAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, localPreviousPeriodStart, localCurrentPeriodStart);
        long activeChangeCurrent = activeStatusChange(institutionId, localCurrentPeriodStart, localPeriodEnd);
        long activeChangePrevious = activeStatusChange(institutionId, localPreviousPeriodStart, localCurrentPeriodStart);
        long applicationsCurrent = applications.countByInstitutionIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            institutionId, currentPeriodStart, periodEnd);
        long applicationsPrevious = applications.countByInstitutionIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            institutionId, previousPeriodStart, currentPeriodStart);
        long registrationsCurrent = auditEvents
            .countByInstitutionIdAndActionAndResourceAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                institutionId, "REGISTER", "COURSE_REGISTRATION", currentPeriodStart, periodEnd);
        long registrationsPrevious = auditEvents
            .countByInstitutionIdAndActionAndResourceAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                institutionId, "REGISTER", "COURSE_REGISTRATION", previousPeriodStart, currentPeriodStart);
        Map<String, ReportDtos.PeriodComparison> changes = Map.of(
            "students", new ReportDtos.PeriodComparison(studentsCreatedCurrent, studentsCreatedPrevious),
            "activeStudents", new ReportDtos.PeriodComparison(activeChangeCurrent, activeChangePrevious),
            "applications", new ReportDtos.PeriodComparison(applicationsCurrent, applicationsPrevious),
            "registeredStudents", new ReportDtos.PeriodComparison(registrationsCurrent, registrationsPrevious));
        List<ReportDtos.TrendPoint> trends = monthlyTrends(institutionId, reportZone);
        return new ReportDtos.Summary(
            students.countByInstitutionId(institutionId),
            students.findAllByInstitutionIdAndStatus(institutionId, StudentStatus.ACTIVE,
                org.springframework.data.domain.Pageable.ofSize(1)).getTotalElements(),
            applications.countByInstitutionId(institutionId),
            invoices.countByCurrencyAndPeriod(institutionId, currency, academicPeriodId),
            loans.countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, LocalDate.now()),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.QUEUE),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.FAILED),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.SENT),
            users.countByInstitutionId(institutionId),
            registeredStudents,
            publishedResults,
            admissions,
            changes,
            academicPeriodId,
            currency,
            java.util.Objects.requireNonNullElse(
                invoices.sumPostedAmountByCurrencyAndPeriod(institutionId, InvoiceStatus.POSTED, currency, academicPeriodId),
                java.math.BigDecimal.ZERO),
            ledger.dashboardBalance(institutionId, currency),
            facultyTotals,
            trends);
    }

    private List<ReportDtos.TrendPoint> monthlyTrends(UUID institutionId, ZoneId zone) {
        YearMonth currentMonth = YearMonth.now(zone);
        return java.util.stream.IntStream.rangeClosed(0, 11)
            .mapToObj(offset -> currentMonth.minusMonths(11L - offset))
            .map(month -> {
                Instant start = month.atDay(1).atStartOfDay(zone).toInstant();
                Instant end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
                LocalDateTime localStart = LocalDateTime.ofInstant(start, zone);
                LocalDateTime localEnd = LocalDateTime.ofInstant(end, zone);
                long newStudents = studentStatusHistory
                    .countByInstitutionIdAndPreviousStatusIsNullAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                        institutionId, localStart, localEnd);
                long monthlyApplications = applications
                    .countByInstitutionIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(institutionId, start, end);
                long monthlyRegistrations = auditEvents
                    .countByInstitutionIdAndActionAndResourceAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
                        institutionId, "REGISTER", "COURSE_REGISTRATION", start, end);
                return new ReportDtos.TrendPoint(
                    month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ROOT) + " " + month.getYear(),
                    newStudents, monthlyApplications, monthlyRegistrations);
            })
            .toList();
    }

    private long activeStatusChange(UUID institutionId, LocalDateTime start, LocalDateTime end) {
        return studentStatusHistory.countByInstitutionIdAndNewStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end)
            - studentStatusHistory.countByInstitutionIdAndPreviousStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end);
    }
}
