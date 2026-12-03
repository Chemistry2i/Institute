package com.server.TIMS.reports.application;

import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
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
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReportService {
    private final StudentRepository students;
    private final AdmissionApplicationRepository applications;
    private final InvoiceRepository invoices;
    private final LibraryLoanRepository loans;
    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final CourseRegistrationRepository registrations;
    private final CourseResultRepository courseResults;
    private final StudentStatusHistoryRepository studentStatusHistory;
    private final AuditEventRepository auditEvents;

    public ReportService(StudentRepository students, AdmissionApplicationRepository applications,
                         InvoiceRepository invoices, LibraryLoanRepository loans,
                         NotificationRepository notifications, UserAccountRepository users,
                         CourseRegistrationRepository registrations, CourseResultRepository courseResults,
                         StudentStatusHistoryRepository studentStatusHistory, AuditEventRepository auditEvents) {
        this.students = students;
        this.applications = applications;
        this.invoices = invoices;
        this.loans = loans;
        this.notifications = notifications;
        this.users = users;
        this.registrations = registrations;
        this.courseResults = courseResults;
        this.studentStatusHistory = studentStatusHistory;
        this.auditEvents = auditEvents;
    }

    @Transactional(readOnly = true)
    public ReportDtos.Summary summary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, Long> admissions = new LinkedHashMap<>();
        for (AdmissionStage stage : AdmissionStage.values()) {
            admissions.put(stage.name(), applications.countByInstitutionIdAndStage(institutionId, stage));
        }
        long registeredStudents = students.findAllByInstitutionId(institutionId,
                org.springframework.data.domain.Pageable.unpaged()).getContent().stream()
            .filter(student -> !registrations.findByInstitutionIdAndStudentIdAndStatus(
                institutionId, student.getId(), RegistrationStatus.REGISTERED).isEmpty())
            .count();
        long publishedResults = students.findAllByInstitutionId(institutionId,
                org.springframework.data.domain.Pageable.unpaged()).getContent().stream()
            .mapToLong(student -> courseResults.findAllByInstitutionIdAndStudentIdAndStatus(
                institutionId, student.getId(), ResultStatus.PUBLISHED).size())
            .sum();
        Instant periodEnd = Instant.now();
        Instant currentPeriodStart = periodEnd.minus(Duration.ofDays(30));
        Instant previousPeriodStart = periodEnd.minus(Duration.ofDays(60));
        LocalDateTime localPeriodEnd = LocalDateTime.ofInstant(periodEnd, ZoneId.systemDefault());
        LocalDateTime localCurrentPeriodStart = LocalDateTime.ofInstant(currentPeriodStart, ZoneId.systemDefault());
        LocalDateTime localPreviousPeriodStart = LocalDateTime.ofInstant(previousPeriodStart, ZoneId.systemDefault());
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
        return new ReportDtos.Summary(
            students.countByInstitutionId(institutionId),
            students.findAllByInstitutionIdAndStatus(institutionId, StudentStatus.ACTIVE,
                org.springframework.data.domain.Pageable.ofSize(1)).getTotalElements(),
            applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).size(),
            invoices.findAllByInstitutionId(institutionId).size(),
            loans.countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, LocalDate.now()),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.QUEUE),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.FAILED),
            notifications.countByInstitutionIdAndStatus(institutionId, NotificationDeliveryStatus.SENT),
            users.countByInstitutionId(institutionId),
            registeredStudents,
            publishedResults,
            admissions,
            changes);
    }

    private long activeStatusChange(UUID institutionId, LocalDateTime start, LocalDateTime end) {
        return studentStatusHistory.countByInstitutionIdAndNewStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end)
            - studentStatusHistory.countByInstitutionIdAndPreviousStatusAndChangedAtGreaterThanEqualAndChangedAtLessThan(
                institutionId, StudentStatus.ACTIVE, start, end);
    }
}
