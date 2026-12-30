package com.server.TIMS.reports.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.application.AcademicOverviewService;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.LedgerEntryRepository;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.identity.repository.StaffWorkloadAssignmentRepository;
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
import com.server.TIMS.teaching.repository.AttendanceRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.math.BigDecimal;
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
import java.util.TreeMap;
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
    private final AttendanceRecordRepository attendanceRecords;
    private final StaffWorkloadAssignmentRepository staffWorkloads;
    private final AcademicOverviewService academicOverview;

    public ReportService(StudentRepository students, AdmissionApplicationRepository applications,
                         InvoiceRepository invoices, LedgerEntryRepository ledger, LibraryLoanRepository loans,
                         NotificationRepository notifications, UserAccountRepository users,
                         CourseRegistrationRepository registrations, CourseResultRepository courseResults,
                         StudentStatusHistoryRepository studentStatusHistory, AuditEventRepository auditEvents,
                         AcademicPeriodRepository academicPeriods, InstitutionRepository institutions,
                         AttendanceRecordRepository attendanceRecords,
                         StaffWorkloadAssignmentRepository staffWorkloads,
                         AcademicOverviewService academicOverview) {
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
        this.attendanceRecords = attendanceRecords;
        this.staffWorkloads = staffWorkloads;
        this.academicOverview = academicOverview;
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
        long progressionEligibleStudents = courseResults.countProgressionEligibleStudents(institutionId);
        long progressionStudents = courseResults.countStudentsWithPublishedResults(institutionId);
        AcademicDtos.InstitutionOverviewResponse overview = academicOverview.currentInstitutionOverview();
        return new ReportDtos.Summary(
            overview.students(),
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
            trends,
            academicPeriodGpas(institutionId),
            progressionEligibleStudents,
            Math.max(0, progressionStudents - progressionEligibleStudents),
            overview.campuses(),
            overview.faculties(),
            overview.departments(),
            overview.programmes(),
            overview.courseUnits());
    }

    private List<ReportDtos.AcademicPeriodGpa> academicPeriodGpas(UUID institutionId) {
        List<AcademicPeriod> recentPeriods =
            academicPeriods.findAllByInstitutionId(institutionId).stream()
                .sorted(Comparator.comparing(AcademicPeriod::getStartsOn).reversed())
                .limit(12)
                .toList();
        if (recentPeriods.isEmpty()) return List.of();
        List<UUID> periodIds = recentPeriods.stream()
            .map(AcademicPeriod::getId)
            .toList();
        Map<PeriodStudentKey, StudentPeriodResults> byStudentAndPeriod = new LinkedHashMap<>();
        for (CourseResultRepository.PublishedGpaInput row :
                courseResults.publishedGpaInputs(institutionId, periodIds)) {
            PeriodStudentKey key = new PeriodStudentKey(row.getAcademicPeriodId(), row.getStudentId());
            StudentPeriodResults studentPeriod = byStudentAndPeriod.computeIfAbsent(key,
                ignored -> new StudentPeriodResults(row.getAcademicYear(), row.getSemester().name(),
                    row.getPeriodStartsOn()));
            GpaInput existing = studentPeriod.courses.get(row.getCourseUnitId());
            if (existing == null || row.getPublishedAt().isAfter(existing.publishedAt())) {
                studentPeriod.courses.put(row.getCourseUnitId(),
                    new GpaInput(row.getGradePoints(), row.getCreditUnits(), row.getPublishedAt()));
            }
        }

        Map<UUID, PeriodGpaTotal> byPeriod = new LinkedHashMap<>();
        for (Map.Entry<PeriodStudentKey, StudentPeriodResults> entry : byStudentAndPeriod.entrySet()) {
            BigDecimal weightedPoints = BigDecimal.ZERO;
            int credits = 0;
            StudentPeriodResults studentPeriod = entry.getValue();
            for (GpaInput course : studentPeriod.courses.values()) {
                if (course.gradePoints() == null || course.creditUnits() <= 0) continue;
                weightedPoints = weightedPoints.add(course.gradePoints()
                    .multiply(BigDecimal.valueOf(course.creditUnits())));
                credits += course.creditUnits();
            }
            if (credits == 0) continue;
            BigDecimal studentGpa = weightedPoints.divide(BigDecimal.valueOf(credits), 3,
                java.math.RoundingMode.HALF_UP);
            byPeriod.computeIfAbsent(entry.getKey().academicPeriodId(),
                ignored -> new PeriodGpaTotal(entry.getKey().academicPeriodId(), studentPeriod))
                .add(studentGpa);
        }
        return byPeriod.values().stream()
            .sorted(Comparator.comparing(total -> total.periodStartsOn))
            .map(total -> new ReportDtos.AcademicPeriodGpa(total.academicPeriodId, total.academicYear,
                total.semester, total.periodStartsOn,
                total.gpaTotal.divide(BigDecimal.valueOf(total.students), 3, java.math.RoundingMode.HALF_UP),
                total.students))
            .toList();
    }

    private List<ReportDtos.TrendPoint> monthlyTrends(UUID institutionId, ZoneId zone) {
        YearMonth currentMonth = YearMonth.now(zone);
        YearMonth firstMonth = currentMonth.minusMonths(11);
        Map<YearMonth, MonthlyTrend> monthly = new TreeMap<>();
        for (int offset = 0; offset < 12; offset++) {
            monthly.put(firstMonth.plusMonths(offset), new MonthlyTrend());
        }
        LocalDate fromDate = firstMonth.atDay(1);
        LocalDate toDate = currentMonth.plusMonths(1).atDay(1);
        Instant fromInstant = fromDate.atStartOfDay(zone).toInstant();
        Instant toInstant = toDate.atStartOfDay(zone).toInstant();
        LocalDateTime fromDateTime = fromDate.atStartOfDay();
        LocalDateTime toDateTime = toDate.atStartOfDay();

        for (AdmissionApplicationRepository.MonthlyAdmissionCohort row :
                applications.monthlyCohorts(institutionId, fromInstant, toInstant)) {
            MonthlyTrend point = trendFor(monthly, row.getTrendYear(), row.getTrendMonth());
            point.enrolledApplications = row.getEnrolledApplications() == null ? 0 : row.getEnrolledApplications();
        }
        for (CourseResultRepository.MonthlyPublishedOutcome row :
                courseResults.monthlyPublishedOutcomes(institutionId, fromDateTime, toDateTime)) {
            MonthlyTrend point = trendFor(monthly, row.getTrendYear(), row.getTrendMonth());
            point.publishedResults = row.getPublishedResults() == null ? 0 : row.getPublishedResults();
            point.passedResults = row.getPassedResults() == null ? 0 : row.getPassedResults();
        }
        for (AttendanceRecordRepository.MonthlyAttendance row :
                attendanceRecords.monthlyAttendance(institutionId, fromDate, toDate)) {
            MonthlyTrend point = trendFor(monthly, row.getTrendYear(), row.getTrendMonth());
            point.attendanceRecords = row.getAttendanceRecords() == null ? 0 : row.getAttendanceRecords();
            point.countedAttendanceRecords = row.getCountedRecords() == null ? 0 : row.getCountedRecords();
            point.presentRecords = row.getPresentRecords() == null ? 0 : row.getPresentRecords();
        }
        for (StaffWorkloadAssignmentRepository.MonthlyWorkload row :
                staffWorkloads.monthlyWorkload(institutionId, fromDate, toDate)) {
            MonthlyTrend point = trendFor(monthly, row.getTrendYear(), row.getTrendMonth());
            point.workloadAssignments = row.getAssignments() == null ? 0 : row.getAssignments();
            point.workloadHours = row.getWorkloadHours() == null ? BigDecimal.ZERO : row.getWorkloadHours();
        }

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
                MonthlyTrend point = monthly.get(month);
                point.newStudents = newStudents;
                point.applications = monthlyApplications;
                point.registrations = monthlyRegistrations;
                return new ReportDtos.TrendPoint(
                    month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ROOT) + " " + month.getYear(),
                    point.newStudents, point.applications, point.registrations, point.enrolledApplications,
                    point.publishedResults, point.passedResults, point.attendanceRecords,
                    point.countedAttendanceRecords, point.presentRecords, point.workloadAssignments,
                    point.workloadHours);
            })
            .toList();
    }

    private MonthlyTrend trendFor(Map<YearMonth, MonthlyTrend> monthly, Integer year, Integer month) {
        if (year == null || month == null) {
            throw new IllegalStateException("A monthly report aggregate is missing its period");
        }
        MonthlyTrend point = monthly.get(YearMonth.of(year, month));
        if (point == null) throw new IllegalStateException("A monthly report aggregate is outside the reporting period");
        return point;
    }

    private static final class MonthlyTrend {
        private long newStudents;
        private long applications;
        private long registrations;
        private long enrolledApplications;
        private long publishedResults;
        private long passedResults;
        private long attendanceRecords;
        private long countedAttendanceRecords;
        private long presentRecords;
        private long workloadAssignments;
        private BigDecimal workloadHours = BigDecimal.ZERO;
    }

    private record PeriodStudentKey(UUID academicPeriodId, UUID studentId) {}
    private record GpaInput(BigDecimal gradePoints, int creditUnits, LocalDateTime publishedAt) {}

    private static final class StudentPeriodResults {
        private final String academicYear;
        private final String semester;
        private final LocalDate periodStartsOn;
        private final Map<UUID, GpaInput> courses = new LinkedHashMap<>();

        private StudentPeriodResults(String academicYear, String semester, LocalDate periodStartsOn) {
            this.academicYear = academicYear;
            this.semester = semester;
            this.periodStartsOn = periodStartsOn;
        }
    }

    private static final class PeriodGpaTotal {
        private final UUID academicPeriodId;
        private final String academicYear;
        private final String semester;
        private final LocalDate periodStartsOn;
        private BigDecimal gpaTotal = BigDecimal.ZERO;
        private long students;

        private PeriodGpaTotal(UUID academicPeriodId, StudentPeriodResults studentPeriod) {
            this.academicPeriodId = academicPeriodId;
            this.academicYear = studentPeriod.academicYear;
            this.semester = studentPeriod.semester;
            this.periodStartsOn = studentPeriod.periodStartsOn;
        }

        private void add(BigDecimal gpa) {
            gpaTotal = gpaTotal.add(gpa);
            students++;
        }
    }

    private long activeStatusChange(UUID institutionId, LocalDateTime start, LocalDateTime end) {
        return studentStatusHistory.countByInstitutionIdAndNewStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end)
            - studentStatusHistory.countByInstitutionIdAndPreviousStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end);
    }
}
