package com.server.TIMS.enterprise.application;

import com.server.TIMS.enterprise.api.EnterpriseDtos;
import com.server.TIMS.enterprise.api.RegulatoryExportPack;
import com.server.TIMS.enterprise.domain.*;
import com.server.TIMS.enterprise.repository.*;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.identity.api.StaffDtos;
import com.server.TIMS.identity.application.StaffService;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.graduation.domain.GraduationCandidate;
import com.server.TIMS.graduation.repository.GraduationCandidateRepository;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EnterpriseService {
    private final GlAccountRepository glAccounts;
    private final FxRateRepository fxRates;
    private final JobPostingRepository jobPostings;
    private final JobApplicantRepository jobApplicants;
    private final LmsAssignmentRepository lmsAssignments;
    private final LmsSubmissionRepository lmsSubmissions;
    private final ConvocationEventRepository convocationEvents;
    private final AlumniProfileRepository alumniProfiles;
    private final ExamScriptCodeRepository examScriptCodes;
    private final RegulatoryExportRepository regulatoryExports;
    private ConvocationAttendeeRepository convocationAttendees;
    private GraduationCandidateRepository graduationCandidates;
    private StudentRepository students;
    private AcademicPeriodRepository academicPeriods;
    private CourseUnitRepository courseUnits;
    private CourseRegistrationRepository registrations;
    private final CurrentStudentProvider currentStudent;
    private final StaffService staffService;

    public EnterpriseService(GlAccountRepository glAccounts, FxRateRepository fxRates,
                             JobPostingRepository jobPostings, JobApplicantRepository jobApplicants,
                             LmsAssignmentRepository lmsAssignments, LmsSubmissionRepository lmsSubmissions,
                             ConvocationEventRepository convocationEvents, AlumniProfileRepository alumniProfiles,
                             ExamScriptCodeRepository examScriptCodes, RegulatoryExportRepository regulatoryExports,
                             CurrentStudentProvider currentStudent, StaffService staffService) {
        this.glAccounts = glAccounts;
        this.fxRates = fxRates;
        this.jobPostings = jobPostings;
        this.jobApplicants = jobApplicants;
        this.lmsAssignments = lmsAssignments;
        this.lmsSubmissions = lmsSubmissions;
        this.convocationEvents = convocationEvents;
        this.alumniProfiles = alumniProfiles;
        this.examScriptCodes = examScriptCodes;
        this.regulatoryExports = regulatoryExports;
        this.currentStudent = currentStudent;
        this.staffService = staffService;
    }

    @Autowired
    public void setConvocationDependencies(ConvocationAttendeeRepository convocationAttendees,
        GraduationCandidateRepository graduationCandidates, StudentRepository students,
        AcademicPeriodRepository academicPeriods, CourseUnitRepository courseUnits,
        CourseRegistrationRepository registrations) {
        this.convocationAttendees = convocationAttendees;
        this.graduationCandidates = graduationCandidates;
        this.students = students;
        this.academicPeriods = academicPeriods;
        this.courseUnits = courseUnits;
        this.registrations = registrations;
    }

    @Transactional
    public EnterpriseDtos.GlAccountResponse createGlAccount(EnterpriseDtos.GlAccountRequest request) {
        GlAccount account = new GlAccount(request.accountCode(), request.accountName(), request.accountType(),
            request.currency(), request.balance());
        account.assignInstitutionId(TenantContext.requireInstitutionId());
        account = glAccounts.save(account);
        return new EnterpriseDtos.GlAccountResponse(account.getId(), account.getAccountCode(),
            account.getAccountName(), account.getAccountType(), account.getCurrency(), account.getBalance(),
            account.isActive(), account.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.GlAccountResponse> glAccounts() {
        return glAccounts.findByInstitutionIdOrderByAccountCodeAsc(TenantContext.requireInstitutionId()).stream()
            .map(account -> new EnterpriseDtos.GlAccountResponse(account.getId(), account.getAccountCode(),
                account.getAccountName(), account.getAccountType(), account.getCurrency(), account.getBalance(),
                account.isActive(), account.getCreatedAt())).toList();
    }

    @Transactional
    public EnterpriseDtos.FxRateResponse createFxRate(EnterpriseDtos.FxRateRequest request) {
        FxRate rate = new FxRate(request.baseCurrency().trim().toUpperCase(),
            request.quoteCurrency().trim().toUpperCase(), request.rate(), request.effectiveDate());
        rate.assignInstitutionId(TenantContext.requireInstitutionId());
        rate = fxRates.save(rate);
        return new EnterpriseDtos.FxRateResponse(rate.getId(), rate.getBaseCurrency(), rate.getQuoteCurrency(),
            rate.getRate(), rate.getEffectiveDate(), rate.isActive(), rate.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.FxRateResponse> fxRates() {
        return fxRates.findByInstitutionIdOrderByEffectiveDateDesc(TenantContext.requireInstitutionId()).stream()
            .map(rate -> new EnterpriseDtos.FxRateResponse(rate.getId(), rate.getBaseCurrency(),
                rate.getQuoteCurrency(), rate.getRate(), rate.getEffectiveDate(), rate.isActive(),
                rate.getCreatedAt())).toList();
    }

    @Transactional
    public EnterpriseDtos.JobPostingResponse createJobPosting(EnterpriseDtos.JobPostingRequest request) {
        JobPosting posting = new JobPosting(request.code(), request.title(), request.department(),
            request.employmentType(), request.closesOn());
        posting.assignInstitutionId(TenantContext.requireInstitutionId());
        posting = jobPostings.save(posting);
        return jobPostingResponse(posting);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.JobPostingResponse> jobPostings() {
        return jobPostings.findByInstitutionIdOrderByCreatedAtDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::jobPostingResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.JobApplicantResponse createJobApplicant(EnterpriseDtos.JobApplicantRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        JobPosting posting = jobPostings.findByIdAndInstitutionId(request.jobPostingId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Job posting not found"));
        if (!"OPEN".equals(posting.getStatus()) || posting.getClosesOn().isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("Applications are closed for this job posting");
        }
        JobApplicant applicant = new JobApplicant(request.jobPostingId(), request.fullName(), request.email(),
            request.phone(), request.qualification());
        applicant.assignInstitutionId(institutionId);
        applicant = jobApplicants.save(applicant);
        return jobApplicantResponse(applicant);
    }

    @Transactional
    public EnterpriseDtos.JobApplicantResponse updateJobApplicant(UUID id, EnterpriseDtos.JobApplicantStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        JobApplicant applicant = jobApplicants.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Applicant not found"));
        applicant.updateStatus(request.status(), request.interviewScore(), request.panelScore(),
            request.panelNotes(), request.panelMembersJson(), request.shortlistingNotes());
        return jobApplicantResponse(jobApplicants.save(applicant));
    }

    @Transactional
    public EnterpriseDtos.HiredCandidateConversionResponse convertHiredCandidateToStaff(
        UUID applicantId, EnterpriseDtos.HiredCandidateConversionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        JobApplicant applicant = jobApplicants.findByIdAndInstitutionIdForUpdate(applicantId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Applicant not found"));
        if (applicant.getConvertedStaffAccountId() != null) {
            return new EnterpriseDtos.HiredCandidateConversionResponse(jobApplicantResponse(applicant),
                applicant.getConvertedStaffAccountId(), true);
        }
        if (!"HIRED".equals(applicant.getStatus())) {
            throw new IllegalArgumentException("Only a hired candidate can be converted to staff");
        }
        JobPosting posting = jobPostings.findByIdAndInstitutionId(applicant.getJobPostingId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Candidate job posting is unavailable"));
        if (posting.getTitle().length() > 100 || posting.getDepartment().length() > 100
            || posting.getEmploymentType().length() > 30) {
            throw new IllegalArgumentException("The job posting title, department, or employment type exceeds staff-profile limits");
        }

        String[] nameParts = applicant.getFullName().trim().split("\\s+", 2);
        String firstName = nameParts[0];
        String lastName = nameParts.length > 1 ? nameParts[1] : "Applicant";
        if (firstName.length() > 80 || lastName.length() > 80
            || (applicant.getPhone() != null && applicant.getPhone().length() > 40)) {
            throw new IllegalArgumentException("Candidate name or phone exceeds staff-profile limits");
        }
        StaffDtos.Response staff = staffService.create(new StaffDtos.CreateRequest(
            request.employeeNumber(), firstName, lastName, applicant.getEmail(), posting.getTitle(),
            posting.getDepartment(), posting.getEmploymentType(), request.startDate(), applicant.getPhone(),
            request.roleNames(), request.primaryAcademicUnitId()));
        applicant.markConvertedToStaff(staff.id());
        jobApplicants.save(applicant);
        return new EnterpriseDtos.HiredCandidateConversionResponse(jobApplicantResponse(applicant),
            staff.id(), false);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.JobApplicantResponse> jobApplicants(UUID postingId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jobApplicants.findByInstitutionIdAndJobPostingIdOrderByCreatedAtDesc(institutionId, postingId).stream()
            .map(this::jobApplicantResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.LmsAssignmentResponse createLmsAssignment(EnterpriseDtos.LmsAssignmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (courseUnits.findByIdAndInstitutionId(request.courseUnitId(), institutionId).isEmpty()
            || academicPeriods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId).isEmpty()) {
            throw new IllegalArgumentException("Assignment course and academic period must belong to this institution");
        }
        LmsAssignment assignment = new LmsAssignment(request.courseUnitId(), request.academicPeriodId(),
            request.title(), request.description(), request.maxScore(), request.dueAt());
        assignment.assignInstitutionId(institutionId);
        assignment = lmsAssignments.save(assignment);
        return lmsAssignmentResponse(assignment);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.LmsAssignmentResponse> lmsAssignments() {
        return lmsAssignments.findByInstitutionIdOrderByDueAtDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::lmsAssignmentResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.LmsSubmissionResponse submitLms(EnterpriseDtos.LmsSubmissionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID studentId = currentStudent.currentStudent().getId();
        LmsAssignment assignment = lmsAssignments.findByIdAndInstitutionId(request.assignmentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
        if (!assignment.isPublished()) {
            throw new IllegalArgumentException("Assignment is not available for submission");
        }
        if (assignment.getDueAt().isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("Assignment submission deadline has passed");
        }
        if (!registrations.existsByInstitutionIdAndStudentIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(
            institutionId, studentId, assignment.getCourseUnitId(), assignment.getAcademicPeriodId(),
            RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("Student is not registered for this course in the assignment period");
        }
        LmsSubmission submission = new LmsSubmission(assignment.getId(), studentId, request.submissionText());
        submission.assignInstitutionId(institutionId);
        submission = lmsSubmissions.save(submission);
        return lmsSubmissionResponse(submission);
    }

    @Transactional
    public EnterpriseDtos.LmsSubmissionResponse gradeLmsSubmission(UUID id, EnterpriseDtos.LmsGradeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LmsSubmission submission = lmsSubmissions.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Submission not found"));
        LmsAssignment assignment = lmsAssignments.findByIdAndInstitutionId(submission.getAssignmentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Submission assignment is unavailable"));
        if (request.score().compareTo(assignment.getMaxScore()) > 0) {
            throw new IllegalArgumentException("Grade cannot exceed the assignment maximum score");
        }
        submission.grade(request.score(), request.feedback());
        return lmsSubmissionResponse(lmsSubmissions.save(submission));
    }

    @Transactional
    public EnterpriseDtos.ConvocationResponse createConvocation(EnterpriseDtos.ConvocationRequest request) {
        if (request.ceremonyDate().isBefore(java.time.LocalDate.now())
            || request.gownFee().signum() < 0) {
            throw new IllegalArgumentException("Convocation date must be current/future and gown fee cannot be negative");
        }
        ConvocationEvent event = new ConvocationEvent(request.title(), request.ceremonyDate(),
            request.venue(), request.gownFee());
        event.assignInstitutionId(TenantContext.requireInstitutionId());
        event = convocationEvents.save(event);
        return convocationResponse(event);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.ConvocationResponse> convocations() {
        return convocationEvents.findByInstitutionIdOrderByCeremonyDateDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::convocationResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.ConvocationAttendeeResponse allocateConvocationAttendee(
        UUID eventId, EnterpriseDtos.ConvocationAttendeeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ConvocationEvent event = convocationEvent(eventId, institutionId);
        if (!"PLANNED".equals(event.getStatus())) {
            throw new IllegalArgumentException("Attendees can only be allocated to planned convocations");
        }
        GraduationCandidate candidate = graduationCandidates.findByIdAndInstitutionId(
            request.candidateId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Graduation candidate not found"));
        if (convocationAttendees.findByInstitutionIdAndEventIdAndCandidateId(
            institutionId, eventId, candidate.getId()).isPresent()) {
            throw new IllegalArgumentException("Candidate already has a ticket allocation for this convocation");
        }
        String seat = request.seatNumber().trim().toUpperCase(java.util.Locale.ROOT);
        if (convocationAttendees.existsByInstitutionIdAndEventIdAndSeatNumber(institutionId, eventId, seat)) {
            throw new IllegalArgumentException("That convocation seat is already allocated");
        }
        String gownSize = request.gownSize() == null ? null : request.gownSize().trim().toUpperCase(java.util.Locale.ROOT);
        if (gownSize != null && !gownSize.isBlank()
            && !List.of("XS", "S", "M", "L", "XL", "2XL", "3XL", "4XL").contains(gownSize)) {
            throw new IllegalArgumentException("Unsupported gown size");
        }
        ConvocationAttendee attendee = new ConvocationAttendee(eventId, candidate.getId(),
            request.guestTickets(), gownSize, seat, request.awardClassification().trim(),
            UUID.randomUUID().toString());
        attendee.assignInstitutionId(institutionId);
        return convocationAttendeeResponse(convocationAttendees.save(attendee), institutionId);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.ConvocationAttendeeResponse> convocationAttendees(UUID eventId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        convocationEvent(eventId, institutionId);
        return convocationAttendees.findAllByInstitutionIdAndEventIdOrderByAwardClassificationAscSeatNumberAsc(
            institutionId, eventId).stream()
            .sorted(java.util.Comparator.comparingInt(
                    (ConvocationAttendee row) -> awardRank(row.getAwardClassification()))
                .thenComparing(ConvocationAttendee::getSeatNumber))
            .map(row -> convocationAttendeeResponse(row, institutionId)).toList();
    }

    @Transactional
    public EnterpriseDtos.ConvocationAttendeeResponse updateConvocationGown(UUID attendeeId,
        EnterpriseDtos.ConvocationGownRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ConvocationAttendee attendee = convocationAttendees.findByIdAndInstitutionIdForUpdate(attendeeId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Convocation attendee not found"));
        convocationEvent(attendee.getEventId(), institutionId);
        attendee.updateGownStatus(request.status());
        return convocationAttendeeResponse(convocationAttendees.save(attendee), institutionId);
    }

    @Transactional
    public EnterpriseDtos.ConvocationAttendeeResponse checkInConvocationAttendee(UUID eventId, String ticketCode) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ConvocationEvent event = convocationEvent(eventId, institutionId);
        if (!event.getCeremonyDate().equals(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("Convocation check-in is only available on the scheduled ceremony date");
        }
        ConvocationAttendee attendee = convocationAttendees
            .findByInstitutionIdAndEventIdAndTicketCode(institutionId, eventId, ticketCode.trim())
            .orElseThrow(() -> new IllegalArgumentException("Convocation ticket is not valid for this event"));
        attendee.checkIn();
        return convocationAttendeeResponse(convocationAttendees.save(attendee), institutionId);
    }

    private ConvocationEvent convocationEvent(UUID eventId, UUID institutionId) {
        return convocationEvents.findByIdAndInstitutionId(eventId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Convocation event not found"));
    }

    private EnterpriseDtos.ConvocationAttendeeResponse convocationAttendeeResponse(
        ConvocationAttendee attendee, UUID institutionId) {
        GraduationCandidate candidate = graduationCandidates.findByIdAndInstitutionId(
            attendee.getCandidateId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Convocation candidate is missing"));
        Student student = students.findByIdAndInstitutionId(candidate.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Convocation student is missing"));
        return new EnterpriseDtos.ConvocationAttendeeResponse(attendee.getId(), attendee.getEventId(),
            attendee.getCandidateId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), attendee.getGuestTickets(),
            attendee.getGownSize(), attendee.getGownStatus(), attendee.getSeatNumber(),
            attendee.getAwardClassification(), attendee.getTicketCode(), attendee.getCheckedInAt(),
            attendee.getCreatedAt());
    }

    private int awardRank(String classification) {
        String normalized = classification == null ? "" : classification.toUpperCase(java.util.Locale.ROOT);
        if (normalized.contains("FIRST") || normalized.contains("DISTINCTION")) return 0;
        if (normalized.contains("SECOND") && normalized.contains("UPPER")) return 1;
        if (normalized.contains("SECOND") && normalized.contains("LOWER")) return 2;
        if (normalized.contains("THIRD")) return 3;
        if (normalized.contains("PASS")) return 4;
        return 5;
    }

    @Transactional
    public EnterpriseDtos.AlumniResponse createAlumni(EnterpriseDtos.AlumniRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!students.existsByIdAndInstitutionId(request.studentId(), institutionId)) {
            throw new IllegalArgumentException("Student not found");
        }
        AlumniProfile profile = new AlumniProfile(request.studentId(), request.graduationYear(),
            request.programmeName(), request.awardClassification(), request.employer(), request.jobTitle(),
            request.email(), request.phone(), request.mentorshipOptIn());
        profile.assignInstitutionId(institutionId);
        profile = alumniProfiles.save(profile);
        return alumniResponse(profile);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.AlumniResponse> alumni() {
        return alumniProfiles.findByInstitutionIdOrderByGraduationYearDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::alumniResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.ExamScriptResponse issueExamScript(EnterpriseDtos.ExamScriptRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!students.existsByIdAndInstitutionId(request.studentId(), institutionId)
            || academicPeriods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId).isEmpty()
            || courseUnits.findByIdAndInstitutionId(request.courseUnitId(), institutionId).isEmpty()) {
            throw new IllegalArgumentException("Exam script course, period, and student must belong to this institution");
        }
        if (!registrations.existsByInstitutionIdAndStudentIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(
            institutionId, request.studentId(), request.courseUnitId(), request.academicPeriodId(),
            RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("Student is not registered for this examination course");
        }
        String code;
        do {
            code = "SCR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (examScriptCodes.existsByInstitutionIdAndScriptCode(institutionId, code));
        ExamScriptCode script = new ExamScriptCode(request.academicPeriodId(), request.courseUnitId(),
            request.studentId(), code);
        script.assignInstitutionId(institutionId);
        script = examScriptCodes.save(script);
        return examScriptResponse(script);
    }

    @Transactional
    public EnterpriseDtos.ExamScriptResponse markExamScript(UUID id, EnterpriseDtos.ExamScriptMarkRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ExamScriptCode script = examScriptCodes.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Exam script not found"));
        script.recordMark(request.mark());
        return examScriptResponse(examScriptCodes.save(script));
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.ExamScriptResponse> examScripts() {
        return examScriptCodes.findByInstitutionIdOrderByCreatedAtDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::examScriptResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.RegulatoryExportResponse createRegulatoryExport(EnterpriseDtos.RegulatoryExportRequest request) {
        RegulatoryExport export = new RegulatoryExport(request.exportType(), request.academicYear(),
            request.recordCount(), request.summary());
        export.assignInstitutionId(TenantContext.requireInstitutionId());
        export = regulatoryExports.save(export);
        return regulatoryExportResponse(export);
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.RegulatoryExportResponse> regulatoryExports() {
        return regulatoryExports.findByInstitutionIdOrderByCreatedAtDesc(TenantContext.requireInstitutionId()).stream()
            .map(this::regulatoryExportResponse).toList();
    }

    private RegulatoryExportTemplateRepository regulatoryExportTemplates;

    @org.springframework.beans.factory.annotation.Autowired
    public void setRegulatoryExportTemplateRepository(RegulatoryExportTemplateRepository regulatoryExportTemplates) {
        this.regulatoryExportTemplates = regulatoryExportTemplates;
    }

    private RegulatoryExportTemplateRepository requireRegulatoryExportTemplates() {
        if (regulatoryExportTemplates == null) {
            throw new IllegalStateException("Regulatory export templates are not configured");
        }
        return regulatoryExportTemplates;
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.RegulatoryExportTemplateResponse> regulatoryExportTemplates() {
        return requireRegulatoryExportTemplates()
            .findAllByInstitutionIdOrderByNameAsc(TenantContext.requireInstitutionId()).stream()
            .map(this::regulatoryExportTemplateResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.RegulatoryExportTemplateResponse createRegulatoryExportTemplate(
            EnterpriseDtos.RegulatoryExportTemplateRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        RegulatoryExportTemplateRepository repository = requireRegulatoryExportTemplates();
        String name = request.name().trim();
        if (repository.existsByInstitutionIdAndNameIgnoreCase(tenant, name)) {
            throw new IllegalArgumentException("A regulatory export template with this name already exists");
        }
        String packType = request.packType().trim();
        try {
            RegulatoryExportPack.valueOf(packType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown regulatory export pack: " + packType);
        }
        RegulatoryExportTemplate template = new RegulatoryExportTemplate(name, packType,
            request.academicYear() != null && !request.academicYear().isBlank() ? request.academicYear().trim() : null,
            request.filtersJson() != null && !request.filtersJson().isBlank() ? request.filtersJson().trim() : null,
            currentActorIdOrNull());
        template.assignInstitutionId(tenant);
        template = repository.save(template);
        return regulatoryExportTemplateResponse(template);
    }

    @Transactional
    public void deleteRegulatoryExportTemplate(UUID id) {
        UUID tenant = TenantContext.requireInstitutionId();
        RegulatoryExportTemplateRepository repository = requireRegulatoryExportTemplates();
        RegulatoryExportTemplate template = repository.findByIdAndInstitutionId(id, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Regulatory export template not found"));
        repository.delete(template);
    }

    private EnterpriseDtos.RegulatoryExportTemplateResponse regulatoryExportTemplateResponse(RegulatoryExportTemplate row) {
        return new EnterpriseDtos.RegulatoryExportTemplateResponse(row.getId(), row.getName(), row.getPackType(),
            row.getAcademicYear(), row.getFiltersJson(), row.getCreatedBy(), row.getCreatedAt());
    }

    private UUID currentActorIdOrNull() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof com.server.TIMS.security.TenantUserDetails user) {
            return user.getUserId();
        }
        return null;
    }

    private EnterpriseDtos.JobPostingResponse jobPostingResponse(JobPosting posting) {
        return new EnterpriseDtos.JobPostingResponse(posting.getId(), posting.getCode(), posting.getTitle(),
            posting.getDepartment(), posting.getEmploymentType(), posting.getClosesOn(), posting.getStatus(),
            posting.getCreatedAt());
    }

    private EnterpriseDtos.JobApplicantResponse jobApplicantResponse(JobApplicant applicant) {
        return new EnterpriseDtos.JobApplicantResponse(applicant.getId(), applicant.getJobPostingId(),
            applicant.getFullName(), applicant.getEmail(), applicant.getPhone(), applicant.getQualification(),
            applicant.getInterviewScore(), applicant.getPanelScore(), applicant.getPanelNotes(),
            applicant.getPanelMembersJson(), applicant.getShortlistingNotes(),
            applicant.getStatus(), applicant.getCreatedAt(),
            applicant.getConvertedStaffAccountId(), applicant.getConvertedAt());
    }

    private EnterpriseDtos.LmsAssignmentResponse lmsAssignmentResponse(LmsAssignment assignment) {
        return new EnterpriseDtos.LmsAssignmentResponse(assignment.getId(), assignment.getCourseUnitId(),
            assignment.getAcademicPeriodId(), assignment.getTitle(), assignment.getDescription(),
            assignment.getMaxScore(), assignment.getDueAt(), assignment.isPublished(), assignment.getCreatedAt());
    }

    private EnterpriseDtos.LmsSubmissionResponse lmsSubmissionResponse(LmsSubmission submission) {
        return new EnterpriseDtos.LmsSubmissionResponse(submission.getId(), submission.getAssignmentId(),
            submission.getStudentId(), submission.getSubmissionText(), submission.getScore(),
            submission.getFeedback(), submission.getStatus(), submission.getSubmittedAt());
    }

    private EnterpriseDtos.ConvocationResponse convocationResponse(ConvocationEvent event) {
        return new EnterpriseDtos.ConvocationResponse(event.getId(), event.getTitle(), event.getCeremonyDate(),
            event.getVenue(), event.getGownFee(), event.getStatus(), event.getCreatedAt());
    }

    private EnterpriseDtos.AlumniResponse alumniResponse(AlumniProfile profile) {
        return new EnterpriseDtos.AlumniResponse(profile.getId(), profile.getStudentId(),
            profile.getGraduationYear(), profile.getProgrammeName(), profile.getAwardClassification(),
            profile.getEmployer(), profile.getJobTitle(), profile.getEmail(), profile.getPhone(),
            profile.isMentorshipOptIn(), profile.getCreatedAt());
    }

    private EnterpriseDtos.ExamScriptResponse examScriptResponse(ExamScriptCode script) {
        return new EnterpriseDtos.ExamScriptResponse(script.getId(), script.getAcademicPeriodId(),
            script.getCourseUnitId(), script.getStudentId(), script.getScriptCode(),
            script.getAnonymousMark(), script.getStatus(), script.getCreatedAt());
    }

    private EnterpriseDtos.RegulatoryExportResponse regulatoryExportResponse(RegulatoryExport export) {
        return new EnterpriseDtos.RegulatoryExportResponse(export.getId(), export.getExportType(),
            export.getAcademicYear(), export.getRecordCount(), export.getSummary(), export.getCreatedAt());
    }
}
