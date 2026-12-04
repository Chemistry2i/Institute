package com.server.TIMS.enterprise.application;

import com.server.TIMS.enterprise.api.EnterpriseDtos;
import com.server.TIMS.enterprise.domain.*;
import com.server.TIMS.enterprise.repository.*;
import com.server.TIMS.security.TenantContext;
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

    public EnterpriseService(GlAccountRepository glAccounts, FxRateRepository fxRates,
                             JobPostingRepository jobPostings, JobApplicantRepository jobApplicants,
                             LmsAssignmentRepository lmsAssignments, LmsSubmissionRepository lmsSubmissions,
                             ConvocationEventRepository convocationEvents, AlumniProfileRepository alumniProfiles,
                             ExamScriptCodeRepository examScriptCodes, RegulatoryExportRepository regulatoryExports) {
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
        if (!jobPostings.existsByIdAndInstitutionId(request.jobPostingId(), institutionId)) {
            throw new IllegalArgumentException("Job posting not found");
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
        JobApplicant applicant = jobApplicants.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Applicant not found"));
        applicant.updateStatus(request.status(), request.interviewScore());
        return jobApplicantResponse(jobApplicants.save(applicant));
    }

    @Transactional(readOnly = true)
    public List<EnterpriseDtos.JobApplicantResponse> jobApplicants(UUID postingId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jobApplicants.findByInstitutionIdAndJobPostingIdOrderByCreatedAtDesc(institutionId, postingId).stream()
            .map(this::jobApplicantResponse).toList();
    }

    @Transactional
    public EnterpriseDtos.LmsAssignmentResponse createLmsAssignment(EnterpriseDtos.LmsAssignmentRequest request) {
        LmsAssignment assignment = new LmsAssignment(request.courseUnitId(), request.academicPeriodId(),
            request.title(), request.description(), request.maxScore(), request.dueAt());
        assignment.assignInstitutionId(TenantContext.requireInstitutionId());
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
        LmsSubmission submission = new LmsSubmission(request.assignmentId(), request.studentId(), request.submissionText());
        submission.assignInstitutionId(TenantContext.requireInstitutionId());
        submission = lmsSubmissions.save(submission);
        return lmsSubmissionResponse(submission);
    }

    @Transactional
    public EnterpriseDtos.LmsSubmissionResponse gradeLmsSubmission(UUID id, EnterpriseDtos.LmsGradeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LmsSubmission submission = lmsSubmissions.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Submission not found"));
        submission.grade(request.score(), request.feedback());
        return lmsSubmissionResponse(lmsSubmissions.save(submission));
    }

    @Transactional
    public EnterpriseDtos.ConvocationResponse createConvocation(EnterpriseDtos.ConvocationRequest request) {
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
    public EnterpriseDtos.AlumniResponse createAlumni(EnterpriseDtos.AlumniRequest request) {
        AlumniProfile profile = new AlumniProfile(request.studentId(), request.graduationYear(),
            request.programmeName(), request.awardClassification(), request.employer(), request.jobTitle(),
            request.email(), request.phone(), request.mentorshipOptIn());
        profile.assignInstitutionId(TenantContext.requireInstitutionId());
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

    private EnterpriseDtos.JobPostingResponse jobPostingResponse(JobPosting posting) {
        return new EnterpriseDtos.JobPostingResponse(posting.getId(), posting.getCode(), posting.getTitle(),
            posting.getDepartment(), posting.getEmploymentType(), posting.getClosesOn(), posting.getStatus(),
            posting.getCreatedAt());
    }

    private EnterpriseDtos.JobApplicantResponse jobApplicantResponse(JobApplicant applicant) {
        return new EnterpriseDtos.JobApplicantResponse(applicant.getId(), applicant.getJobPostingId(),
            applicant.getFullName(), applicant.getEmail(), applicant.getPhone(), applicant.getQualification(),
            applicant.getInterviewScore(), applicant.getStatus(), applicant.getCreatedAt());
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
