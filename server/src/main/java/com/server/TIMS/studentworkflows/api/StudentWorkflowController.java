package com.server.TIMS.studentworkflows.api;

import com.server.TIMS.studentworkflows.application.StudentWorkflowService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/student-workflows")
public class StudentWorkflowController {
    private final StudentWorkflowService service;

    public StudentWorkflowController(StudentWorkflowService service) {
        this.service = service;
    }

    // ---- Student Self-Service ----
    @GetMapping("/me/summary")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.MyStudentWorkflowsSummary mySummary() {
        return service.mySummary();
    }

    @PostMapping("/me/programme-changes")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.ProgrammeChangeResponse submitMyProgrammeChange(
            @Valid @RequestBody StudentWorkflowDtos.ProgrammeChangeCreateRequest req) {
        return service.createProgrammeChange(req, true);
    }

    @PostMapping("/me/course-add-drops")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.CourseAddDropResponse submitMyCourseAddDrop(
            @Valid @RequestBody StudentWorkflowDtos.CourseAddDropCreateRequest req) {
        return service.createCourseAddDrop(req, true);
    }

    @PostMapping("/me/credit-transfers")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.CreditTransferResponse submitMyCreditTransfer(
            @Valid @RequestBody StudentWorkflowDtos.CreditTransferCreateRequest req) {
        return service.createCreditTransfer(req, true);
    }

    @PostMapping("/me/retakes")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.RetakeResponse submitMyRetake(
            @Valid @RequestBody StudentWorkflowDtos.RetakeCreateRequest req) {
        return service.createRetake(req, true);
    }

    @PostMapping("/me/special-exams")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.SpecialExamResponse submitMySpecialExam(
            @Valid @RequestBody StudentWorkflowDtos.SpecialExamCreateRequest req) {
        return service.createSpecialExam(req, true);
    }

    @PostMapping("/me/results-appeals")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.ResultsAppealResponse submitMyResultsAppeal(
            @Valid @RequestBody StudentWorkflowDtos.ResultsAppealCreateRequest req) {
        return service.createResultsAppeal(req, true);
    }

    @PostMapping("/me/deferments")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.DefermentResponse submitMyDeferment(
            @Valid @RequestBody StudentWorkflowDtos.DefermentCreateRequest req) {
        return service.createDeferment(req, true);
    }

    @PostMapping("/me/complaints")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.ComplaintResponse submitMyComplaint(
            @Valid @RequestBody StudentWorkflowDtos.ComplaintCreateRequest req) {
        return service.createComplaint(req, true);
    }

    // ---- Staff: Programme Change ----
    @GetMapping("/programme-changes")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'academics:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ProgrammeChangeResponse> programmeChanges() {
        return service.listProgrammeChanges();
    }

    @PostMapping("/programme-changes")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.ProgrammeChangeResponse createProgrammeChange(
            @Valid @RequestBody StudentWorkflowDtos.ProgrammeChangeCreateRequest req) {
        return service.createProgrammeChange(req, false);
    }

    @PostMapping("/programme-changes/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.ProgrammeChangeResponse decideProgrammeChange(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ProgrammeChangeDecisionRequest req) {
        return service.decideProgrammeChange(id, req);
    }

    // ---- Staff: Course Add / Drop ----
    @GetMapping("/course-add-drops")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'academics:read', 'administration:manage')")
    public List<StudentWorkflowDtos.CourseAddDropResponse> courseAddDrops() {
        return service.listCourseAddDrops();
    }

    @PostMapping("/course-add-drops")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.CourseAddDropResponse createCourseAddDrop(
            @Valid @RequestBody StudentWorkflowDtos.CourseAddDropCreateRequest req) {
        return service.createCourseAddDrop(req, false);
    }

    @PostMapping("/course-add-drops/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.CourseAddDropResponse decideCourseAddDrop(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.CourseAddDropDecisionRequest req) {
        return service.decideCourseAddDrop(id, req);
    }

    // ---- Staff: Credit Transfers ----
    @GetMapping("/credit-transfers")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'academics:read', 'administration:manage')")
    public List<StudentWorkflowDtos.CreditTransferResponse> creditTransfers() {
        return service.listCreditTransfers();
    }

    @PostMapping("/credit-transfers")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.CreditTransferResponse createCreditTransfer(
            @Valid @RequestBody StudentWorkflowDtos.CreditTransferCreateRequest req) {
        return service.createCreditTransfer(req, false);
    }

    @PostMapping("/credit-transfers/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.CreditTransferResponse decideCreditTransfer(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.CreditTransferDecisionRequest req) {
        return service.decideCreditTransfer(id, req);
    }

    // ---- Staff: Retakes & Supplementary ----
    @GetMapping("/retakes")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'registration:confirm', 'administration:manage')")
    public List<StudentWorkflowDtos.RetakeResponse> retakes() {
        return service.listRetakes();
    }

    @PostMapping("/retakes")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.RetakeResponse createRetake(
            @Valid @RequestBody StudentWorkflowDtos.RetakeCreateRequest req) {
        return service.createRetake(req, false);
    }

    // ---- Staff: Special Exams ----
    @GetMapping("/special-exams")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'administration:manage')")
    public List<StudentWorkflowDtos.SpecialExamResponse> specialExams() {
        return service.listSpecialExams();
    }

    @PostMapping("/special-exams")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.SpecialExamResponse createSpecialExam(
            @Valid @RequestBody StudentWorkflowDtos.SpecialExamCreateRequest req) {
        return service.createSpecialExam(req, false);
    }

    @PostMapping("/special-exams/{id}/decide")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.SpecialExamResponse decideSpecialExam(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.SpecialExamDecisionRequest req) {
        return service.decideSpecialExam(id, req);
    }

    // ---- Staff: Results Appeals ----
    @GetMapping("/results-appeals")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ResultsAppealResponse> resultsAppeals() {
        return service.listResultsAppeals();
    }

    @PostMapping("/results-appeals")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.ResultsAppealResponse createResultsAppeal(
            @Valid @RequestBody StudentWorkflowDtos.ResultsAppealCreateRequest req) {
        return service.createResultsAppeal(req, false);
    }

    @PostMapping("/results-appeals/{id}/decide")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.ResultsAppealResponse decideResultsAppeal(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ResultsAppealDecisionRequest req) {
        return service.decideResultsAppeal(id, req);
    }

    // ---- Staff: Deferment & Return ----
    @GetMapping("/deferments")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.DefermentResponse> deferments() {
        return service.listDeferments();
    }

    @PostMapping("/deferments")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.DefermentResponse createDeferment(
            @Valid @RequestBody StudentWorkflowDtos.DefermentCreateRequest req) {
        return service.createDeferment(req, false);
    }

    @PostMapping("/deferments/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.DefermentResponse decideDeferment(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.DefermentDecisionRequest req) {
        return service.decideDeferment(id, req);
    }

    // ---- Staff: Disciplinary & Complaints ----
    @GetMapping("/disciplinary")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.DisciplinaryResponse> disciplinaryCases() {
        return service.listDisciplinaryCases();
    }

    @PostMapping("/disciplinary")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryResponse createDisciplinaryCase(
            @Valid @RequestBody StudentWorkflowDtos.DisciplinaryCreateRequest req) {
        return service.createDisciplinaryCase(req);
    }

    @PostMapping("/disciplinary/{id}/update")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryResponse updateDisciplinaryCase(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.DisciplinaryUpdateRequest req) {
        return service.updateDisciplinaryCase(id, req);
    }

    @GetMapping("/complaints")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ComplaintResponse> complaints() {
        return service.listComplaints();
    }

    @PostMapping("/complaints/{id}/resolve")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.ComplaintResponse resolveComplaint(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ComplaintResolveRequest req) {
        return service.resolveComplaint(id, req);
    }

    // ---- Staff: Exam Papers & Timetables ----
    @GetMapping("/exam-papers")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ExamPaperResponse> examPapers() {
        return service.listExamPapers();
    }

    @PostMapping("/exam-papers")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:marks', 'administration:manage')")
    public StudentWorkflowDtos.ExamPaperResponse createExamPaper(
            @Valid @RequestBody StudentWorkflowDtos.ExamPaperCreateRequest req) {
        return service.createExamPaper(req);
    }

    @PostMapping("/exam-papers/{id}/moderate")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.ExamPaperResponse moderateExamPaper(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ExamPaperModerateRequest req) {
        return service.moderateExamPaper(id, req);
    }

    @GetMapping("/exam-timetables")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'student:portal', 'administration:manage')")
    public List<StudentWorkflowDtos.ExamTimetableResponse> examTimetables() {
        return service.listExamTimetables();
    }

    @PostMapping("/exam-timetables")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'timetabling:manage', 'administration:manage')")
    public StudentWorkflowDtos.ExamTimetableResponse createExamTimetable(
            @Valid @RequestBody StudentWorkflowDtos.ExamTimetableCreateRequest req) {
        return service.createExamTimetable(req);
    }

    // ---- 1.7 Academic Probation & Discontinuation ----
    @GetMapping("/probation")
    @PreAuthorize("hasAnyAuthority('academics:read', 'registration:confirm', 'administration:manage')")
    public List<StudentWorkflowDtos.ProbationResponse> probationRecords() {
        return service.listProbationRecords();
    }

    @PostMapping("/probation")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.ProbationResponse createProbationRecord(
            @Valid @RequestBody StudentWorkflowDtos.ProbationCreateRequest req) {
        return service.createProbationRecord(req);
    }

    @PostMapping("/probation/{id}/update")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.ProbationResponse updateProbationRecord(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ProbationUpdateRequest req) {
        return service.updateProbationRecord(id, req);
    }

    // ---- 2.1 Student Profile Change Requests ----
    @PostMapping("/me/profile-changes")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.ProfileChangeResponse submitMyProfileChange(
            @Valid @RequestBody StudentWorkflowDtos.ProfileChangeCreateRequest req) {
        return service.createProfileChange(req, true);
    }

    @GetMapping("/profile-changes")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'students:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ProfileChangeResponse> profileChanges() {
        return service.listProfileChanges();
    }

    @PostMapping("/profile-changes/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'students:manage', 'administration:manage')")
    public StudentWorkflowDtos.ProfileChangeResponse decideProfileChange(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ProfileChangeDecisionRequest req) {
        return service.decideProfileChange(id, req);
    }

    @PostMapping("/probation/evaluate-period")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.ProbationEvaluationSummary evaluatePeriodProbation(@RequestParam UUID academicPeriodId) {
        return service.evaluatePeriodProbation(academicPeriodId);
    }

    @GetMapping("/me/degree-audit")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.DegreeAuditResponse myDegreeAudit() {
        return service.degreeAudit(null, true);
    }

    @GetMapping("/degree-audit/{studentId}")
    @PreAuthorize("hasAnyAuthority('academics:read', 'registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.DegreeAuditResponse studentDegreeAudit(@PathVariable UUID studentId) {
        return service.degreeAudit(studentId, false);
    }

    // ---- Check5: Results Remarks ----
    @PostMapping("/me/results-remarks")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.ResultsRemarkResponse submitMyResultsRemark(
            @Valid @RequestBody StudentWorkflowDtos.ResultsRemarkCreateRequest req) {
        return service.createResultsRemark(req, true);
    }

    @GetMapping("/results-remarks")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ResultsRemarkResponse> resultsRemarks() {
        return service.listResultsRemarks();
    }

    @PostMapping("/results-remarks")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.ResultsRemarkResponse createResultsRemark(
            @Valid @RequestBody StudentWorkflowDtos.ResultsRemarkCreateRequest req) {
        return service.createResultsRemark(req, false);
    }

    @PostMapping("/results-remarks/{id}/decide")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.ResultsRemarkResponse decideResultsRemark(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ResultsRemarkDecisionRequest req) {
        return service.decideResultsRemark(id, req);
    }

    // ---- Check5: Academic Improvement Plans ----
    @GetMapping("/improvement-plans")
    @PreAuthorize("hasAnyAuthority('academics:read', 'registration:confirm', 'administration:manage')")
    public List<StudentWorkflowDtos.ImprovementPlanResponse> improvementPlans() {
        return service.listImprovementPlans();
    }

    @PostMapping("/improvement-plans")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'administration:manage')")
    public StudentWorkflowDtos.ImprovementPlanResponse createImprovementPlan(
            @Valid @RequestBody StudentWorkflowDtos.ImprovementPlanCreateRequest req) {
        return service.createImprovementPlan(req);
    }

    @PostMapping("/improvement-plans/{id}/update")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'administration:manage')")
    public StudentWorkflowDtos.ImprovementPlanResponse updateImprovementPlan(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ImprovementPlanUpdateRequest req) {
        return service.updateImprovementPlan(id, req);
    }

    // ---- Check5: Discontinuation Records ----
    @GetMapping("/discontinuations")
    @PreAuthorize("hasAnyAuthority('academics:read', 'registration:confirm', 'administration:manage')")
    public List<StudentWorkflowDtos.DiscontinuationResponse> discontinuations() {
        return service.listDiscontinuations();
    }

    @PostMapping("/discontinuations")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'administration:manage')")
    public StudentWorkflowDtos.DiscontinuationResponse createDiscontinuation(
            @Valid @RequestBody StudentWorkflowDtos.DiscontinuationCreateRequest req) {
        return service.createDiscontinuation(req);
    }

    @PostMapping("/discontinuations/{id}/decide")
    @PreAuthorize("hasAnyAuthority('academics:manage', 'administration:manage')")
    public StudentWorkflowDtos.DiscontinuationResponse decideDiscontinuation(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.DiscontinuationDecisionRequest req) {
        return service.decideDiscontinuation(id, req);
    }

    // ---- Check5: Supplementary Examinations ----
    @GetMapping("/supplementary-exams")
    @PreAuthorize("hasAnyAuthority('examinations:read', 'administration:manage')")
    public List<StudentWorkflowDtos.SupplementaryExamResponse> supplementaryExams() {
        return service.listSupplementaryExams();
    }

    @PostMapping("/supplementary-exams")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.SupplementaryExamResponse createSupplementaryExam(
            @Valid @RequestBody StudentWorkflowDtos.SupplementaryExamCreateRequest req) {
        return service.createSupplementaryExam(req);
    }

    @PostMapping("/supplementary-exams/{id}/update")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public StudentWorkflowDtos.SupplementaryExamResponse updateSupplementaryExam(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.SupplementaryExamUpdateRequest req) {
        return service.updateSupplementaryExam(id, req);
    }

    // ---- Check5: Disciplinary Evidence, Hearings & Decisions ----
    @GetMapping("/disciplinary/{caseId}/evidence")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.DisciplinaryEvidenceResponse> disciplinaryEvidence(@PathVariable UUID caseId) {
        return service.listDisciplinaryEvidence(caseId);
    }

    @PostMapping("/disciplinary/{caseId}/evidence")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryEvidenceResponse createDisciplinaryEvidence(
            @PathVariable UUID caseId, @Valid @RequestBody StudentWorkflowDtos.DisciplinaryEvidenceCreateRequest req) {
        return service.createDisciplinaryEvidence(caseId, req);
    }

    @GetMapping("/disciplinary/{caseId}/hearings")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.DisciplinaryHearingResponse> disciplinaryHearings(@PathVariable UUID caseId) {
        return service.listDisciplinaryHearings(caseId);
    }

    @PostMapping("/disciplinary/{caseId}/hearings")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryHearingResponse createDisciplinaryHearing(
            @PathVariable UUID caseId, @Valid @RequestBody StudentWorkflowDtos.DisciplinaryHearingCreateRequest req) {
        return service.createDisciplinaryHearing(caseId, req);
    }

    @PostMapping("/disciplinary/hearings/{id}/update")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryHearingResponse updateDisciplinaryHearing(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.DisciplinaryHearingUpdateRequest req) {
        return service.updateDisciplinaryHearing(id, req);
    }

    @GetMapping("/disciplinary/{caseId}/decisions")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.DisciplinaryDecisionResponse> disciplinaryDecisions(@PathVariable UUID caseId) {
        return service.listDisciplinaryDecisions(caseId);
    }

    @PostMapping("/disciplinary/{caseId}/decisions")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.DisciplinaryDecisionResponse createDisciplinaryDecision(
            @PathVariable UUID caseId, @Valid @RequestBody StudentWorkflowDtos.DisciplinaryDecisionCreateRequest req) {
        return service.createDisciplinaryDecision(caseId, req);
    }

    // ---- Check5: Complaint Assignments & Resolutions ----
    @GetMapping("/complaints/{complaintId}/assignments")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ComplaintAssignmentResponse> complaintAssignments(@PathVariable UUID complaintId) {
        return service.listComplaintAssignments(complaintId);
    }

    @PostMapping("/complaints/{complaintId}/assignments")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.ComplaintAssignmentResponse createComplaintAssignment(
            @PathVariable UUID complaintId, @Valid @RequestBody StudentWorkflowDtos.ComplaintAssignmentCreateRequest req) {
        return service.createComplaintAssignment(complaintId, req);
    }

    @PostMapping("/complaint-assignments/{id}/update")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.ComplaintAssignmentResponse updateComplaintAssignment(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.ComplaintAssignmentUpdateRequest req) {
        return service.updateComplaintAssignment(id, req);
    }

    @GetMapping("/complaints/{complaintId}/resolutions")
    @PreAuthorize("hasAnyAuthority('welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.ComplaintResolutionResponse> complaintResolutions(@PathVariable UUID complaintId) {
        return service.listComplaintResolutions(complaintId);
    }

    @PostMapping("/complaints/{complaintId}/resolutions")
    @PreAuthorize("hasAnyAuthority('welfare:manage', 'administration:manage')")
    public StudentWorkflowDtos.ComplaintResolutionResponse createComplaintResolution(
            @PathVariable UUID complaintId, @Valid @RequestBody StudentWorkflowDtos.ComplaintResolutionCreateRequest req) {
        return service.createComplaintResolution(complaintId, req);
    }

    // ---- Check5: Student Return Requests ----
    @PostMapping("/me/student-returns")
    @PreAuthorize("hasAuthority('student:portal')")
    public StudentWorkflowDtos.StudentReturnResponse submitMyStudentReturn(
            @Valid @RequestBody StudentWorkflowDtos.StudentReturnCreateRequest req) {
        return service.createStudentReturn(req, true);
    }

    @GetMapping("/student-returns")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'welfare:read', 'administration:manage')")
    public List<StudentWorkflowDtos.StudentReturnResponse> studentReturns() {
        return service.listStudentReturns();
    }

    @PostMapping("/student-returns")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.StudentReturnResponse createStudentReturn(
            @Valid @RequestBody StudentWorkflowDtos.StudentReturnCreateRequest req) {
        return service.createStudentReturn(req, false);
    }

    @PostMapping("/student-returns/{id}/decide")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public StudentWorkflowDtos.StudentReturnResponse decideStudentReturn(
            @PathVariable UUID id, @Valid @RequestBody StudentWorkflowDtos.StudentReturnDecisionRequest req) {
        return service.decideStudentReturn(id, req);
    }
}
