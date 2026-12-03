package com.server.TIMS.scholarship.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.scholarship.api.ScholarshipDtos;
import com.server.TIMS.scholarship.domain.ScholarshipApplication;
import com.server.TIMS.scholarship.domain.ScholarshipApplicationStatus;
import com.server.TIMS.scholarship.domain.ScholarshipProgram;
import com.server.TIMS.scholarship.repository.ScholarshipApplicationRepository;
import com.server.TIMS.scholarship.repository.ScholarshipProgramRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ScholarshipService {
    private final ScholarshipProgramRepository programs;
    private final ScholarshipApplicationRepository applications;
    private final StudentRepository students;
    private final AcademicPeriodRepository periods;
    private final AuditService audit;

    public ScholarshipService(ScholarshipProgramRepository programs,
                              ScholarshipApplicationRepository applications,
                              StudentRepository students, AcademicPeriodRepository periods,
                              AuditService audit) {
        this.programs = programs;
        this.applications = applications;
        this.students = students;
        this.periods = periods;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ScholarshipDtos.ProgramResponse> programs() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return programs.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId)
            .stream().map(program -> programResponse(program, institutionId)).toList();
    }

    @Transactional
    public ScholarshipDtos.ProgramResponse createProgram(ScholarshipDtos.ProgramRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        validateProgram(request);
        String code = request.code().trim().toUpperCase();
        if (programs.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("Scholarship program code is already in use");
        }
        ScholarshipProgram program = new ScholarshipProgram(code, request.name().trim(),
            request.sponsorName().trim(), request.currency().trim().toUpperCase(),
            request.committedAmount(), request.maximumAwardAmount(),
            request.eligibilityCriteria().trim(), request.opensOn(), request.closesOn(), actorId);
        program.assignInstitutionId(institutionId);
        programs.save(program);
        audit.record(actorId, "CREATE", "SCHOLARSHIP_PROGRAM", program.getId().toString(),
            "Scholarship program " + code + " created");
        return programResponse(program, institutionId);
    }

    @Transactional
    public ScholarshipDtos.ProgramResponse updateProgram(UUID programId, ScholarshipDtos.ProgramRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        validateProgram(request);
        ScholarshipProgram program = programs.findByIdAndInstitutionIdForUpdate(programId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship program not found"));
        if (!program.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Scholarship program code cannot be changed");
        }
        BigDecimal allocated = allocatedAmount(program, institutionId);
        if (request.committedAmount().compareTo(allocated) < 0) {
            throw new IllegalArgumentException("Committed amount cannot be lower than existing approved awards");
        }
        if (applications.existsByInstitutionIdAndProgramId(institutionId, programId)
            && !program.getCurrency().equalsIgnoreCase(request.currency().trim())) {
            throw new IllegalArgumentException("Currency cannot be changed after applications have been submitted");
        }
        program.update(request.name().trim(), request.sponsorName().trim(),
            request.currency().trim().toUpperCase(), request.committedAmount(),
            request.maximumAwardAmount(), request.eligibilityCriteria().trim(),
            request.opensOn(), request.closesOn());
        audit.record(actorId, "UPDATE", "SCHOLARSHIP_PROGRAM", programId.toString(),
            "Scholarship program updated");
        return programResponse(program, institutionId);
    }

    @Transactional
    public ScholarshipDtos.ProgramResponse changeProgramActive(UUID programId, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ScholarshipProgram program = programs.findByIdAndInstitutionIdForUpdate(programId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship program not found"));
        program.changeActive(active);
        audit.record(actorId, active ? "ACTIVATE" : "DEACTIVATE", "SCHOLARSHIP_PROGRAM",
            programId.toString(), active ? "Scholarship program reopened" : "Scholarship program closed");
        return programResponse(program, institutionId);
    }

    @Transactional(readOnly = true)
    public List<ScholarshipDtos.ApplicationResponse> applications(UUID programId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (programId != null && programs.findByIdAndInstitutionId(programId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Scholarship program not found");
        }
        List<ScholarshipApplication> rows = programId == null
            ? applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId)
            : applications.findAllByInstitutionIdAndProgramIdOrderByCreatedAtDesc(institutionId, programId);
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(ScholarshipApplication::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<UUID, ScholarshipProgram> programById = programs.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(ScholarshipApplication::getProgramId).distinct().toList())
            .stream().collect(Collectors.toMap(ScholarshipProgram::getId, Function.identity()));
        Map<UUID, AcademicPeriod> periodById = periods.findAllByInstitutionId(institutionId)
            .stream().collect(Collectors.toMap(AcademicPeriod::getId, Function.identity()));
        return rows.stream().map(row -> applicationResponse(row, studentById, programById, periodById)).toList();
    }

    @Transactional
    public ScholarshipDtos.ApplicationResponse createApplication(ScholarshipDtos.ApplicationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ScholarshipProgram program = programs.findByIdAndInstitutionIdForUpdate(request.programId(), institutionId)
            .filter(ScholarshipProgram::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active scholarship program not found"));
        Student student = students.findByIdAndInstitutionIdForUpdate(request.studentId(), institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .filter(AcademicPeriod::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active academic period not found"));
        LocalDate today = LocalDate.now();
        if (today.isBefore(program.getOpensOn()) || today.isAfter(program.getClosesOn())) {
            throw new IllegalArgumentException("Scholarship application window is closed");
        }
        if (request.requestedAmount().compareTo(program.getMaximumAwardAmount()) > 0) {
            throw new IllegalArgumentException("Requested amount exceeds the program maximum award");
        }
        if (applications.existsByInstitutionIdAndProgramIdAndStudentIdAndAcademicPeriodId(
            institutionId, program.getId(), student.getId(), period.getId())) {
            throw new IllegalArgumentException("This student already has an application for the selected period");
        }
        validateRenewal(request, institutionId);
        String reference = "SCH-" + today.getYear() + "-" + UUID.randomUUID().toString()
            .replace("-", "").substring(0, 8).toUpperCase();
        ScholarshipApplication application = new ScholarshipApplication(reference, program.getId(),
            student.getId(), period.getId(), request.requestedAmount(),
            request.personalStatement().trim(), request.renewalOfApplicationId(), actorId);
        application.assignInstitutionId(institutionId);
        applications.save(application);
        audit.record(actorId, "SUBMIT", "SCHOLARSHIP_APPLICATION", application.getId().toString(),
            "Scholarship application " + reference + " submitted");
        return applicationResponse(application,
            Map.of(student.getId(), student), Map.of(program.getId(), program), Map.of(period.getId(), period));
    }

    @Transactional
    public ScholarshipDtos.ApplicationResponse startReview(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ScholarshipApplication application = applications.findByIdAndInstitutionIdForUpdate(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship application not found"));
        application.startReview(actorId);
        audit.record(actorId, "START_REVIEW", "SCHOLARSHIP_APPLICATION", applicationId.toString(),
            "Scholarship application review started");
        return applicationDetails(application, institutionId);
    }

    @Transactional
    public ScholarshipDtos.ApplicationResponse decide(UUID applicationId, ScholarshipDtos.ReviewDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ScholarshipApplication application = applications.findByIdAndInstitutionIdForUpdate(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship application not found"));
        ScholarshipProgram program = programs.findByIdAndInstitutionIdForUpdate(application.getProgramId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship program not found"));
        String note = request.decisionNote() == null ? "" : request.decisionNote().trim();
        BigDecimal approvedAmount = request.approvedAmount();
        if (request.status() == ScholarshipApplicationStatus.APPROVED) {
            if (approvedAmount == null) {
                throw new IllegalArgumentException("Approved amount is required for an award decision");
            }
            if (approvedAmount.compareTo(application.getRequestedAmount()) > 0) {
                throw new IllegalArgumentException("Approved amount cannot exceed the amount requested");
            }
            if (approvedAmount.compareTo(program.getMaximumAwardAmount()) > 0) {
                throw new IllegalArgumentException("Approved amount exceeds the program maximum award");
            }
            BigDecimal allocated = allocatedAmount(program, institutionId);
            if (allocated.add(approvedAmount).compareTo(program.getCommittedAmount()) > 0) {
                throw new IllegalArgumentException("This award would exceed the sponsor's remaining commitment");
            }
        } else if (note.isBlank()) {
            throw new IllegalArgumentException("A decision note is required when rejecting an application");
        } else {
            approvedAmount = null;
        }
        application.decide(request.status(), approvedAmount, note, actorId);
        audit.record(actorId, request.status().name(), "SCHOLARSHIP_APPLICATION", applicationId.toString(),
            note.isBlank() ? "Scholarship application approved" : note);
        return applicationDetails(application, institutionId);
    }

    private void validateProgram(ScholarshipDtos.ProgramRequest request) {
        if (request.closesOn().isBefore(request.opensOn())) {
            throw new IllegalArgumentException("Application close date cannot be before its open date");
        }
        if (request.maximumAwardAmount().compareTo(request.committedAmount()) > 0) {
            throw new IllegalArgumentException("Maximum award cannot exceed the sponsor commitment");
        }
    }

    private void validateRenewal(ScholarshipDtos.ApplicationRequest request, UUID institutionId) {
        if (request.renewalOfApplicationId() == null) return;
        ScholarshipApplication previous = applications.findByIdAndInstitutionId(
                request.renewalOfApplicationId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Previous scholarship award not found"));
        if (previous.getStatus() != ScholarshipApplicationStatus.APPROVED
            || !previous.getProgramId().equals(request.programId())
            || !previous.getStudentId().equals(request.studentId())
            || previous.getAcademicPeriodId().equals(request.academicPeriodId())) {
            throw new IllegalArgumentException("Renewal must refer to a prior approved award for this student and program");
        }
        if (applications.existsByInstitutionIdAndRenewalOfApplicationId(institutionId, previous.getId())) {
            throw new IllegalArgumentException("A renewal application already exists for this award");
        }
    }

    private ScholarshipDtos.ProgramResponse programResponse(ScholarshipProgram program, UUID institutionId) {
        BigDecimal allocated = allocatedAmount(program, institutionId);
        return new ScholarshipDtos.ProgramResponse(program.getId(), program.getCode(), program.getName(),
            program.getSponsorName(), program.getCurrency(), program.getCommittedAmount(), allocated,
            program.getCommittedAmount().subtract(allocated), program.getMaximumAwardAmount(),
            program.getEligibilityCriteria(), program.getOpensOn(), program.getClosesOn(),
            program.isActive(), program.getCreatedBy(), program.getCreatedAt());
    }

    private BigDecimal allocatedAmount(ScholarshipProgram program, UUID institutionId) {
        BigDecimal amount = applications.sumApprovedAmount(institutionId, program.getId(),
            ScholarshipApplicationStatus.APPROVED);
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private ScholarshipDtos.ApplicationResponse applicationDetails(ScholarshipApplication application, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(application.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship applicant not found"));
        ScholarshipProgram program = programs.findByIdAndInstitutionId(application.getProgramId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Scholarship program not found"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(application.getAcademicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        return applicationResponse(application, Map.of(student.getId(), student),
            Map.of(program.getId(), program), Map.of(period.getId(), period));
    }

    private ScholarshipDtos.ApplicationResponse applicationResponse(
        ScholarshipApplication application, Map<UUID, Student> studentById,
        Map<UUID, ScholarshipProgram> programById, Map<UUID, AcademicPeriod> periodById) {
        Student student = studentById.get(application.getStudentId());
        ScholarshipProgram program = programById.get(application.getProgramId());
        AcademicPeriod period = periodById.get(application.getAcademicPeriodId());
        if (student == null || program == null || period == null) {
            throw new IllegalStateException("Scholarship application is missing an institution-scoped related record");
        }
        return new ScholarshipDtos.ApplicationResponse(application.getId(), application.getReference(),
            program.getId(), program.getCode(), program.getName(), program.getSponsorName(), program.getCurrency(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            period.getId(), period.getAcademicYear(), period.getSemester().name(),
            application.getRequestedAmount(), application.getPersonalStatement(),
            application.getRenewalOfApplicationId(), application.getStatus(), application.getApprovedAmount(),
            application.getDecisionNote(), application.getCreatedAt(), application.getReviewedAt(),
            application.getDecidedAt());
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }
}
