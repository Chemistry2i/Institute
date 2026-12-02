package com.server.TIMS.reports.application;

import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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

    public ReportService(StudentRepository students, AdmissionApplicationRepository applications,
                         InvoiceRepository invoices, LibraryLoanRepository loans,
                         NotificationRepository notifications, UserAccountRepository users,
                         CourseRegistrationRepository registrations, CourseResultRepository courseResults) {
        this.students = students;
        this.applications = applications;
        this.invoices = invoices;
        this.loans = loans;
        this.notifications = notifications;
        this.users = users;
        this.registrations = registrations;
        this.courseResults = courseResults;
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
            admissions);
    }
}
