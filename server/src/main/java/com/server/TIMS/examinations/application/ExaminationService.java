package com.server.TIMS.examinations.application;
import com.server.TIMS.academic.domain.GradeBand;
import com.server.TIMS.academic.domain.GradingScale;
import com.server.TIMS.academic.repository.GradeBandRepository;
import com.server.TIMS.academic.repository.GradingScaleRepository;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.domain.*;
import com.server.TIMS.examinations.repository.*;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.security.SecureRandom;
import java.util.*;
@Service
public class ExaminationService {
 private final AssessmentComponentRepository components;
 private final AssessmentMarkRepository marks;
 private final CourseResultRepository results;
 private final ResultCorrectionRepository corrections;
 private final CourseOfferingRepository offerings;
 private final StudentRepository students;
 private final GradingScaleRepository scales;
 private final GradeBandRepository bands;
 private final AcademicPeriodRepository periods;
 private final AuditService audit;
 private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
 private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;
 private com.server.TIMS.academic.repository.ProgrammeRepository programmes;
 private CourseUnitRepository courses;
 private CourseRegistrationRepository registrations;
 private com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules;
 private com.server.TIMS.examinations.repository.AwardClassificationRuleRepository classificationRules;
 private com.server.TIMS.examinations.repository.ExternalExaminerGrantRepository externalExaminerGrants;
 private com.server.TIMS.examinations.repository.ExternalExaminerModerationRepository externalExaminerModerations;
 private com.server.TIMS.examinations.repository.ExternalExaminerMarksheetSignoffRepository externalExaminerMarksheetSignoffs;
 private com.server.TIMS.enterprise.repository.ExamScriptCodeRepository examScriptCodes;
 private static final SecureRandom EXTERNAL_TOKEN_RANDOM = new SecureRandom();
 public ExaminationService(AssessmentComponentRepository components,AssessmentMarkRepository marks,CourseResultRepository results,
                           ResultCorrectionRepository corrections,CourseOfferingRepository offerings,StudentRepository students,
                           GradingScaleRepository scales,GradeBandRepository bands,AcademicPeriodRepository periods,AuditService audit){
  this.components=components;this.marks=marks;this.results=results;this.corrections=corrections;this.offerings=offerings;
  this.students=students;this.scales=scales;this.bands=bands;this.periods=periods;this.audit=audit;
 }
 private void assertAssignedOfferingWriter(com.server.TIMS.teaching.domain.CourseOffering offering, UUID actorId) {
  if (offering.getAssignedStaffId() == null || !offering.getAssignedStaffId().equals(actorId)) {
   if (!hasExamOversightAuthority()) {
    throw new org.springframework.security.access.AccessDeniedException(
     "Only the lecturer assigned to this course offering may enter or submit marks");
   }
  }
 }
 private boolean hasAuthority(String expected) {
  var auth = SecurityContextHolder.getContext().getAuthentication();
  return auth != null && auth.getAuthorities().stream().anyMatch(authority -> expected.equals(authority.getAuthority()));
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setGovernanceDependencies(com.server.TIMS.governance.application.OrganisationalScopeService scopeService,
                                       com.server.TIMS.academic.repository.ProgrammeRepository programmes){
  this.scopeService=scopeService;this.programmes=programmes;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setApprovalEngine(com.server.TIMS.governance.application.ApprovalEngineService approvalEngine){
  this.approvalEngine=approvalEngine;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setReportingAndPolicyDependencies(CourseUnitRepository courses,
        CourseRegistrationRepository registrations,
        com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules) {
  this.courses=courses;this.registrations=registrations;this.institutionalRules=institutionalRules;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setExtendedExaminationDependencies(
        com.server.TIMS.examinations.repository.AwardClassificationRuleRepository classificationRules,
        com.server.TIMS.examinations.repository.ExternalExaminerGrantRepository externalExaminerGrants,
        com.server.TIMS.enterprise.repository.ExamScriptCodeRepository examScriptCodes) {
  this.classificationRules=classificationRules;
  this.externalExaminerGrants=externalExaminerGrants;
  this.examScriptCodes=examScriptCodes;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setExternalExaminerModerationRepository(
        com.server.TIMS.examinations.repository.ExternalExaminerModerationRepository externalExaminerModerations) {
  this.externalExaminerModerations=externalExaminerModerations;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setExternalExaminerMarksheetSignoffRepository(
        com.server.TIMS.examinations.repository.ExternalExaminerMarksheetSignoffRepository signoffs) {
  this.externalExaminerMarksheetSignoffs=signoffs;
 }
 @Transactional(readOnly=true) public ExaminationDtos.DashboardSummaryResponse dashboardSummary(){
  UUID institution=TenantContext.requireInstitutionId();
  long progressionEligible=results.countProgressionEligibleStudents(institution);
  long studentsWithPublishedResults=results.countStudentsWithPublishedResults(institution);
  return new ExaminationDtos.DashboardSummaryResponse(
   components.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.ComponentStatusCount(row.getStatus(),row.getCount())).toList(),
   marks.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.MarkStatusCount(row.getStatus(),row.getCount())).toList(),
   results.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.ResultStatusCount(row.getStatus(),row.getCount())).toList(),
   corrections.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.CorrectionStatusCount(row.getStatus(),row.getCount())).toList(),
   results.countByInstitutionIdAndStatusAndPassStatus(institution,ResultStatus.PUBLISHED,true),
   results.countByInstitutionIdAndStatusAndPassStatus(institution,ResultStatus.PUBLISHED,false),
   progressionEligible,
   Math.max(0,studentsWithPublishedResults-progressionEligible));
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.ComponentResponse> components(UUID offeringId){UUID institution=TenantContext.requireInstitutionId();assertOfferingScope(offeringId);return components.findAllByInstitutionIdAndOfferingId(institution,offeringId).stream().map(this::component).toList();}
 @Transactional public ExaminationDtos.ComponentResponse createComponent(ExaminationDtos.ComponentRequest request){
  UUID institution=TenantContext.requireInstitutionId();
  assertOfferingScope(request.offeringId());
  offerings.findByIdAndInstitutionId(request.offeringId(),institution).filter(r->r.isActive()).orElseThrow(()->new IllegalArgumentException("Active course offering not found"));
  if(request.weight().compareTo(BigDecimal.ZERO)<=0||request.maximumScore().compareTo(BigDecimal.ZERO)<=0)throw new IllegalArgumentException("Weight and maximum score must be positive");
  if(components.existsByInstitutionIdAndOfferingIdAndCodeIgnoreCase(institution,request.offeringId(),request.code().trim()))throw new IllegalArgumentException("Assessment component code is already in use");
  BigDecimal total=components.findAllByInstitutionIdAndOfferingId(institution,request.offeringId()).stream().map(AssessmentComponent::getWeight).reduce(BigDecimal.ZERO,BigDecimal::add).add(request.weight());
  if(total.compareTo(new BigDecimal("100"))>0)throw new IllegalArgumentException("Assessment weights cannot exceed 100%");
  AssessmentComponent row=new AssessmentComponent(request.offeringId(),request.code().trim(),request.name().trim(),request.weight(),request.maximumScore());row.assignInstitutionId(institution);components.save(row);
  audit.record(null,"CREATE","ASSESSMENT_COMPONENT",row.getId().toString(),"Assessment component created");return component(row);
 }
 @Transactional public ExaminationDtos.MarkResponse recordMark(UUID componentId,ExaminationDtos.MarkRequest request){
  UUID institution=TenantContext.requireInstitutionId();
  AssessmentComponent component=components.findByIdAndInstitutionIdForUpdate(componentId,institution).orElseThrow(()->new IllegalArgumentException("Assessment component not found"));
  assertOfferingScope(component.getOfferingId());
  if(component.getStatus()!=AssessmentStatus.DRAFT)throw new IllegalArgumentException("Marks can only be entered for draft assessment components");
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(component.getOfferingId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Course offering not found"));
  UUID actor=actorId();
  assertAssignedOfferingWriter(offering, actor);
  if(request.score().compareTo(BigDecimal.ZERO)<0||request.score().compareTo(component.getMaximumScore())>0)throw new IllegalArgumentException("Mark is outside the component maximum");
  students.findByIdAndInstitutionId(request.studentId(),institution).orElseThrow(()->new IllegalArgumentException("Student not found"));
  AssessmentMark row=marks.findByInstitutionIdAndComponentIdAndStudentIdForUpdate(institution,componentId,request.studentId()).orElse(null);
  if(row==null){row=new AssessmentMark(componentId,request.studentId(),request.score(),null);row.assignInstitutionId(institution);marks.save(row);}
  else row.setScore(request.score());
  audit.record(null,"RECORD","ASSESSMENT_MARK",row.getId().toString(),"Assessment mark recorded");return mark(row);
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.MarkResponse> marks(UUID componentId){UUID institution=TenantContext.requireInstitutionId();assertOfferingScope(componentRequired(componentId,institution).getOfferingId());return marks.findAllByInstitutionIdAndComponentId(institution,componentId).stream().map(this::mark).toList();}
 @Transactional public ExaminationDtos.MarkResponse submitMark(UUID markId){
  UUID institution=TenantContext.requireInstitutionId();
  AssessmentMark initial=marks.findByIdAndInstitutionId(markId,institution).orElseThrow(()->new IllegalArgumentException("Assessment mark not found"));
  AssessmentComponent component=components.findByIdAndInstitutionIdForUpdate(initial.getComponentId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Assessment component not found"));
  assertOfferingScope(component.getOfferingId());
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(component.getOfferingId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Course offering not found"));
  assertAssignedOfferingWriter(offering, actorId());
  if(component.getStatus()!=AssessmentStatus.DRAFT)throw new IllegalArgumentException("Only draft assessment components accept mark submissions");
  AssessmentMark row=marks.findByIdAndInstitutionIdForUpdate(markId,institution).orElseThrow(()->new IllegalArgumentException("Assessment mark not found"));row.submit();
  audit.record(null,"SUBMIT","ASSESSMENT_MARK",markId.toString(),"Assessment mark submitted");return mark(row);
 }
 @Transactional public ExaminationDtos.ComponentResponse submitComponent(UUID componentId){
  UUID institution=TenantContext.requireInstitutionId();
  AssessmentComponent row=components.findByIdAndInstitutionIdForUpdate(componentId,institution).orElseThrow(()->new IllegalArgumentException("Assessment component not found"));
  assertOfferingScope(row.getOfferingId());
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(row.getOfferingId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Course offering not found"));
  assertAssignedOfferingWriter(offering, actorId());
  row.submit();audit.record(null,"SUBMIT","ASSESSMENT_COMPONENT",componentId.toString(),"Assessment component submitted");
  return component(row);
 }
 @Transactional public ExaminationDtos.ResultResponse calculateResult(ExaminationDtos.ResultRequest request){
  UUID institution=TenantContext.requireInstitutionId();
  assertOfferingScope(request.offeringId());
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(request.offeringId(),institution).filter(r->r.isActive()).orElseThrow(()->new IllegalArgumentException("Course offering not found"));
  students.findByIdAndInstitutionId(request.studentId(),institution).orElseThrow(()->new IllegalArgumentException("Student not found"));
  GradingScale scale=scales.findByIdAndInstitutionId(request.gradingScaleId(),institution).filter(GradingScale::isActive).orElseThrow(()->new IllegalArgumentException("Active grading scale not found"));
  com.server.TIMS.academic.domain.AcademicPeriod period=periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(),institution).orElseThrow(()->new IllegalArgumentException("Academic period not found"));
  if(scale.getEffectiveFrom().isAfter(period.getStartsOn())||(scale.getEffectiveTo()!=null&&scale.getEffectiveTo().isBefore(period.getStartsOn())))throw new IllegalArgumentException("Grading scale is not effective for this academic period");
  List<AssessmentComponent> componentRows=components.findAllByInstitutionIdAndOfferingId(institution,request.offeringId());
  if(componentRows.isEmpty())throw new IllegalArgumentException("No assessment components configured");
  BigDecimal componentWeight=componentRows.stream().map(AssessmentComponent::getWeight).reduce(BigDecimal.ZERO,BigDecimal::add);
  if(componentWeight.compareTo(new BigDecimal("100"))!=0)throw new IllegalArgumentException("Assessment weights must total 100%");
  BigDecimal courseworkTotal=BigDecimal.ZERO;
  BigDecimal examTotal=BigDecimal.ZERO;
  for(AssessmentComponent component:componentRows){
   AssessmentMark mark=marks.findByInstitutionIdAndComponentIdAndStudentId(institution,component.getId(),request.studentId()).orElseThrow(()->new IllegalArgumentException("Missing mark for "+component.getName()));
   if(mark.getStatus()!=MarkStatus.SUBMITTED&&mark.getStatus()!=MarkStatus.APPROVED)throw new IllegalArgumentException("All marks must be submitted before calculation");
   BigDecimal normalized=mark.getScore().divide(component.getMaximumScore(),12,RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
   BigDecimal weighted=normalized.multiply(component.getWeight()).divide(new BigDecimal("100"),6,RoundingMode.HALF_UP);
   String label=(component.getCode()+" "+component.getName()).toUpperCase(Locale.ROOT);
   if((label.contains("EXAM")||label.contains("FINAL"))&&!label.contains("COURSEWORK")&&!label.contains("MID")){
    examTotal=examTotal.add(weighted);
   }else{
    courseworkTotal=courseworkTotal.add(weighted);
   }
  }
  courseworkTotal=courseworkTotal.setScale(3,RoundingMode.HALF_UP);
  examTotal=examTotal.setScale(3,RoundingMode.HALF_UP);
  BigDecimal total=courseworkTotal.add(examTotal).setScale(3,RoundingMode.HALF_UP);
  total=applyRetakePolicy(institution, request.studentId(), offering, scale, total);
  if(total.compareTo(scale.getMinimumScore())<0||total.compareTo(scale.getMaximumScore())>0)throw new IllegalArgumentException("Calculated result is outside grading scale range");
  final UUID gradingScaleId=scale.getId();
  final BigDecimal calculatedTotal=total;
  GradeBand band=bands.findAllByInstitutionIdAndGradingScaleId(institution,gradingScaleId).stream().filter(row->calculatedTotal.compareTo(row.getMinimumScore())>=0&&calculatedTotal.compareTo(row.getMaximumScore())<=0).findFirst().orElseThrow(()->new IllegalArgumentException("No grade band matches the calculated score"));
  CourseResult row=results.findByInstitutionIdAndOfferingIdAndStudentId(institution,request.offeringId(),request.studentId()).orElse(null);
  if(row!=null){throw new IllegalArgumentException("A course result already exists; use the correction workflow");}
  row=new CourseResult(request.offeringId(),request.studentId(),scale.getId(),total,band.getGrade(),band.getGradePoints(),band.isPassGrade());
  row.setComponentMarks(courseworkTotal,examTotal);
  row.assignInstitutionId(institution);results.save(row);
  audit.record(null,"CALCULATE","COURSE_RESULT",row.getId().toString(),"Course result calculated using grading scale "+scale.getCode());return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse submitResult(UUID id){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(row.getOfferingId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Course offering not found"));
  UUID actor=actorId();
  assertAssignedOfferingWriter(offering,actor);
  if (approvalEngine == null || scopeService == null) {
   throw new IllegalStateException("Examination approval workflow is unavailable");
  }
  UUID departmentId = departmentIdForOffering(offering, institution);
  UUID facultyOrSchoolId = scopeService.approvalUnitForProgramme(offering.getProgrammeId());
  approvalEngine.submitCourseResult(id, departmentId, facultyOrSchoolId,
   "Course result " + id + " for offering " + offering.getId());
  row.submit();
  audit.record(actor,"SUBMIT_RESULT","COURSE_RESULT",id.toString(),"Course result submitted for HOD verification");
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse hodVerify(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  assertOfferingUnitScope(row.getOfferingId(),institution);
  scopeService.assertAppointmentForOffering(com.server.TIMS.identity.domain.StaffLeadershipPosition.HEAD_OF_DEPARTMENT,row.getOfferingId());
  actOnResultApproval(id, 1, "APPROVE", decision.note().trim());
  row.hodVerify(actorId(),decision.note().trim());
  audit.record(actorId(),"HOD_VERIFY","COURSE_RESULT",id.toString(),"Course result verified by HOD: "+decision.note().trim());
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse returnForCorrection(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  int stepOrder = switch (row.getStatus()) {
   case SUBMITTED -> {
    scopeService.assertAppointmentForOffering(
     com.server.TIMS.identity.domain.StaffLeadershipPosition.HEAD_OF_DEPARTMENT,row.getOfferingId());
    yield 1;
   }
   case HOD_VERIFIED -> {
    scopeService.assertAppointmentForOffering(
     com.server.TIMS.identity.domain.StaffLeadershipPosition.EXAMINATION_COORDINATOR,row.getOfferingId());
    yield 2;
   }
   case MODERATED -> {
    scopeService.assertAppointmentForOffering(
     com.server.TIMS.identity.domain.StaffLeadershipPosition.DEAN_OF_FACULTY,row.getOfferingId());
    yield 3;
   }
   case DEAN_REVIEWED -> {
    if (!hasExamOversightAuthority()) {
     throw new org.springframework.security.access.AccessDeniedException(
      "Central examinations authority is required to return Dean-reviewed results");
    }
    yield 4;
   }
   default -> throw new IllegalArgumentException("Course result is not awaiting an approval decision");
  };
  actOnResultApproval(id, stepOrder, "RETURN", decision.note().trim());
  row.returnForCorrection(actorId(),decision.note().trim());
  audit.record(actorId(),"RETURN_FOR_CORRECTION","COURSE_RESULT",id.toString(),"Course result returned for correction: "+decision.note().trim());
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse deanReview(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  assertOfferingUnitScope(row.getOfferingId(),institution);
  scopeService.assertAppointmentForOffering(com.server.TIMS.identity.domain.StaffLeadershipPosition.DEAN_OF_FACULTY,row.getOfferingId());
  actOnResultApproval(id, 3, "APPROVE", decision.note().trim());
  row.deanReview(actorId(),decision.note().trim());
  audit.record(actorId(),"DEAN_REVIEW","COURSE_RESULT",id.toString(),"Course result reviewed by Dean: "+decision.note().trim());
  return result(row);
 }
 private void assertOfferingUnitScope(UUID offeringId,UUID institution){
  assertOfferingScope(offeringId);
 }
 private void assertOfferingScope(UUID offeringId) {
  if (scopeService == null) {
   throw new IllegalStateException("Organisational scope service is unavailable");
  }
  scopeService.assertCanAccessOffering(offeringId);
 }
 private AssessmentComponent componentRequired(UUID componentId, UUID institution) {
  return components.findByIdAndInstitutionId(componentId, institution)
   .orElseThrow(() -> new IllegalArgumentException("Assessment component not found"));
 }
 private boolean hasExamOversightAuthority(){
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null)return false;
  return auth.getAuthorities().stream().anyMatch(a->Set.of("examinations:institution:manage","administration:manage","ROLE_SUPER_ADMINISTRATOR").contains(a.getAuthority()));
 }
 @Transactional public ExaminationDtos.ResultResponse moderate(UUID id,ExaminationDtos.ModerationDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  scopeService.assertAppointmentForOffering(com.server.TIMS.identity.domain.StaffLeadershipPosition.EXAMINATION_COORDINATOR,row.getOfferingId());
  actOnResultApproval(id, 2, decision.approved() ? "APPROVE" : "RETURN", decision.note().trim());
  row.moderate(actorId(),decision.note().trim(),decision.approved());
  audit.record(actorId(),decision.approved()?"MODERATE":"RETURN_MODERATION","COURSE_RESULT",id.toString(),
   "Course result moderation decision: "+decision.note().trim());return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse approve(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  if (!hasExamOversightAuthority()) {
   throw new org.springframework.security.access.AccessDeniedException("Central examinations authority is required to approve results");
  }
  actOnResultApproval(id, 4, "APPROVE", decision.note().trim());
  row.approve(actorId(),decision.note().trim());
  audit.record(actorId(),"APPROVE","COURSE_RESULT",id.toString(),"Course result approved: "+decision.note().trim());return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse publish(UUID id){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  if (!hasAuthority("examinations:publish") && !hasAuthority("administration:manage")
      && !hasAuthority("ROLE_SUPER_ADMINISTRATOR")) {
   throw new org.springframework.security.access.AccessDeniedException("Registrar publication authority is required");
  }
  actOnResultApproval(id, 5, "APPROVE", "Published by Registrar");
  row.publish();audit.record(actorId(),"PUBLISH","COURSE_RESULT",id.toString(),"Course result published");return result(row);
 }
 private void actOnResultApproval(UUID id, int stepOrder, String decision, String note) {
  if (approvalEngine == null) {
   throw new IllegalStateException("Examination approval workflow is unavailable");
  }
  approvalEngine.actOnCourseResult(id, stepOrder, decision, note);
 }
 private UUID departmentIdForOffering(CourseOffering offering, UUID institution) {
  if (programmes == null) throw new IllegalStateException("Programme repository is unavailable");
  return programmes.findByIdAndInstitutionId(offering.getProgrammeId(), institution)
   .map(com.server.TIMS.academic.domain.Programme::getDepartmentId)
   .filter(Objects::nonNull)
   .orElseThrow(() -> new IllegalArgumentException("Course offering programme must be assigned to a department"));
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.ResultResponse> offeringResults(UUID offeringId){UUID institution=TenantContext.requireInstitutionId();assertOfferingScope(offeringId);return results.findAllByInstitutionIdAndOfferingId(institution,offeringId).stream().map(this::result).toList();}
 private com.server.TIMS.studentworkflows.repository.AcademicProbationRecordRepository probationRecords;
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setProbationRecords(com.server.TIMS.studentworkflows.repository.AcademicProbationRecordRepository probationRecords){this.probationRecords=probationRecords;}
 @Transactional(readOnly=true) public ExaminationDtos.TranscriptResponse transcript(UUID studentId){
  UUID institution=TenantContext.requireInstitutionId();students.findByIdAndInstitutionId(studentId,institution).orElseThrow(()->new IllegalArgumentException("Student not found"));
  List<ExaminationDtos.ResultResponse> published=results.findAllByInstitutionIdAndStudentIdAndStatus(institution,studentId,ResultStatus.PUBLISHED).stream().map(this::result).toList();
  BigDecimal cumulative=weightedAverage(institution, published, null);
  UUID latestPeriodId=published.stream().map(row->offerings.findByIdAndInstitutionId(row.offeringId(),institution).orElse(null))
      .filter(Objects::nonNull).max(Comparator.comparing(offering->periods.findByIdAndInstitutionId(
          offering.getAcademicPeriodId(),institution).map(com.server.TIMS.academic.domain.AcademicPeriod::getStartsOn)
          .orElse(java.time.LocalDate.MIN))).map(com.server.TIMS.teaching.domain.CourseOffering::getAcademicPeriodId).orElse(null);
  BigDecimal semesterGpa=weightedAverage(institution,published,latestPeriodId);
  Map<UUID,Boolean> passedByCourse=new HashMap<>();
  for(ExaminationDtos.ResultResponse row:published){
   UUID courseUnitId=offerings.findByIdAndInstitutionId(row.offeringId(),institution)
       .map(com.server.TIMS.teaching.domain.CourseOffering::getCourseUnitId)
       .orElse(row.offeringId());
   passedByCourse.merge(courseUnitId,row.passStatus(),Boolean::logicalOr);
  }
  boolean pass=!passedByCourse.isEmpty()&&passedByCourse.values().stream().allMatch(Boolean::booleanValue);
  String progression=pass?"ELIGIBLE_FOR_PROGRESSION":"NOT_ELIGIBLE";
  if(probationRecords!=null){
   var activeProbation=probationRecords.findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(institution,studentId).stream()
       .filter(p->"ACTIVE".equals(p.getStatus()))
       .findFirst().orElse(null);
   if(activeProbation!=null){progression=activeProbation.getStanding();}
  }
  return new ExaminationDtos.TranscriptResponse(studentId,semesterGpa,cumulative,progression,published);
 }

 @Transactional(readOnly=true)
 public List<ExaminationDtos.AwardClassificationRuleResponse> awardClassificationRules(UUID programmeId) {
  UUID institution=TenantContext.requireInstitutionId();
  requireClassificationDependencies();
  programmes.findByIdAndInstitutionId(programmeId,institution)
      .orElseThrow(()->new IllegalArgumentException("Programme not found"));
  return classificationRules.findAllByInstitutionIdAndProgrammeIdOrderByMinimumCgpaAsc(
      institution,programmeId).stream().map(this::classificationRule).toList();
 }

 @Transactional
 public List<ExaminationDtos.AwardClassificationRuleResponse> replaceAwardClassificationRules(
        UUID programmeId,ExaminationDtos.AwardClassificationRulesRequest request) {
  UUID institution=TenantContext.requireInstitutionId();
  requireClassificationDependencies();
  programmes.findByIdAndInstitutionId(programmeId,institution)
      .orElseThrow(()->new IllegalArgumentException("Programme not found"));
  List<ExaminationDtos.AwardClassificationRuleRequest> requested=request.rules();
  Set<String> names=new HashSet<>();
  List<ExaminationDtos.AwardClassificationRuleRequest> ordered=requested.stream()
      .sorted(Comparator.comparing(ExaminationDtos.AwardClassificationRuleRequest::minimumCgpa)).toList();
  ExaminationDtos.AwardClassificationRuleRequest previous=null;
  for(var rule:ordered) {
   String normalized=rule.classification().trim().toLowerCase(Locale.ROOT);
   if(!names.add(normalized))throw new IllegalArgumentException("Classification names must be unique");
   if(rule.minimumCgpa().signum()<0||
       (rule.maximumCgpa()!=null&&rule.maximumCgpa().compareTo(rule.minimumCgpa())<=0)) {
    throw new IllegalArgumentException("Classification GPA ranges must have a non-negative minimum and a greater maximum");
   }
   if(previous!=null&&(previous.maximumCgpa()==null||
       rule.minimumCgpa().compareTo(previous.maximumCgpa())<=0)) {
    throw new IllegalArgumentException("Classification GPA ranges must not overlap");
   }
   previous=rule;
  }
  classificationRules.deleteAllByInstitutionIdAndProgrammeId(institution,programmeId);
  List<ExaminationDtos.AwardClassificationRuleResponse> saved=new ArrayList<>();
  for(var rule:ordered) {
   var row=new AwardClassificationRule(programmeId,rule.classification().trim(),
       rule.minimumCgpa(),rule.maximumCgpa());
   row.assignInstitutionId(institution);
   classificationRules.save(row);
   saved.add(classificationRule(row));
  }
  audit.record(actorId(),"REPLACE","AWARD_CLASSIFICATION_RULES",programmeId.toString(),
      "Award classification ranges replaced");
  return saved;
 }

 @Transactional(readOnly=true)
 public ExaminationDtos.AwardClassificationResponse awardClassification(UUID studentId) {
  UUID institution=TenantContext.requireInstitutionId();
  requireClassificationDependencies();
  var student=students.findByIdAndInstitutionId(studentId,institution)
      .orElseThrow(()->new IllegalArgumentException("Student not found"));
  List<ExaminationDtos.ResultResponse> published=results
      .findAllByInstitutionIdAndStudentIdAndStatus(institution,studentId,ResultStatus.PUBLISHED)
      .stream().map(this::result).toList();
  BigDecimal cgpa=weightedAverage(institution,published,null);
  List<AwardClassificationRule> rules=classificationRules
      .findAllByInstitutionIdAndProgrammeIdOrderByMinimumCgpaAsc(institution,student.getProgrammeId());
  AwardClassificationRule match=published.isEmpty()?null:rules.stream().filter(rule->cgpa.compareTo(rule.getMinimumCgpa())>=0
      &&(rule.getMaximumCgpa()==null||cgpa.compareTo(rule.getMaximumCgpa())<=0))
      .findFirst().orElse(null);
  return new ExaminationDtos.AwardClassificationResponse(studentId,student.getProgrammeId(),cgpa,
      match==null?null:match.getClassification(),!rules.isEmpty());
 }

 @Transactional
 public ExaminationDtos.ExternalExaminerGrantIssuedResponse issueExternalExaminerGrant(
        ExaminationDtos.ExternalExaminerGrantRequest request) {
  UUID institution=TenantContext.requireInstitutionId();
  requireExternalExaminerDependencies();
  periods.findByIdAndInstitutionId(request.academicPeriodId(),institution)
      .orElseThrow(()->new IllegalArgumentException("Academic period not found"));
  Instant now=Instant.now();
  if(request.expiresAt().isBefore(now.plusSeconds(900))
      ||request.expiresAt().isAfter(now.plusSeconds(30L*24*60*60))) {
   throw new IllegalArgumentException("External examiner access must expire between 15 minutes and 30 days");
  }
  byte[] tokenBytes=new byte[32];
  EXTERNAL_TOKEN_RANDOM.nextBytes(tokenBytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
  ExternalExaminerGrant grant=new ExternalExaminerGrant(request.academicPeriodId(),
      request.examinerName().trim(),hashExternalToken(token),request.expiresAt(),actorId());
  grant.assignInstitutionId(institution);
  externalExaminerGrants.save(grant);
  audit.record(actorId(),"ISSUE","EXTERNAL_EXAMINER_GRANT",grant.getId().toString(),
      "Time-limited external examiner access issued for academic period "+request.academicPeriodId());
  return new ExaminationDtos.ExternalExaminerGrantIssuedResponse(externalGrant(grant),token);
 }

 @Transactional(readOnly=true)
 public List<ExaminationDtos.ExternalExaminerGrantResponse> externalExaminerGrants() {
  UUID institution=TenantContext.requireInstitutionId();
  requireExternalExaminerDependencies();
  return externalExaminerGrants.findAllByInstitutionIdOrderByCreatedAtDesc(institution)
      .stream().map(this::externalGrant).toList();
 }

 @Transactional
 public ExaminationDtos.ExternalExaminerGrantResponse revokeExternalExaminerGrant(UUID grantId) {
  UUID institution=TenantContext.requireInstitutionId();
  requireExternalExaminerDependencies();
  ExternalExaminerGrant grant=externalExaminerGrants.findByIdAndInstitutionId(grantId,institution)
      .orElseThrow(()->new IllegalArgumentException("External examiner grant not found"));
  grant.revoke();
  audit.record(actorId(),"REVOKE","EXTERNAL_EXAMINER_GRANT",grantId.toString(),
      "External examiner access revoked");
  return externalGrant(grant);
 }

 @Transactional(readOnly=true)
 public ExaminationDtos.ExternalExaminerScriptResponse externalExaminerScripts(UUID grantId,String bearerToken) {
  requireExternalExaminerDependencies();
  if(bearerToken==null||bearerToken.isBlank()) {
   throw new org.springframework.security.access.AccessDeniedException("External examiner access is invalid or expired");
  }
  ExternalExaminerGrant grant=externalExaminerGrants
      .findByIdAndTokenHashAndRevokedAtIsNullAndExpiresAtAfter(grantId,hashExternalToken(bearerToken),Instant.now())
      .orElseThrow(()->new org.springframework.security.access.AccessDeniedException(
          "External examiner access is invalid or expired"));
  List<ExaminationDtos.ExternalExaminerScriptRow> rows=examScriptCodes
      .findAllByInstitutionIdAndAcademicPeriodIdOrderByCreatedAtAsc(
          grant.getInstitutionId(),grant.getAcademicPeriodId()).stream()
      .map(script->{
       CourseUnit course=courses.findByIdAndInstitutionId(script.getCourseUnitId(),grant.getInstitutionId())
           .orElse(null);
       return course==null?null:new ExaminationDtos.ExternalExaminerScriptRow(
           course.getCode(),course.getTitle(),script.getScriptCode(),script.getAnonymousMark(),script.getStatus());
      }).filter(Objects::nonNull).toList();
  return new ExaminationDtos.ExternalExaminerScriptResponse(grant.getAcademicPeriodId(),
      grant.getExaminerName(),grant.getExpiresAt(),rows);
 }

 @Transactional
 public ExaminationDtos.ExternalExaminerModerationResponse submitExternalExaminerModeration(
        UUID grantId, String bearerToken, ExaminationDtos.ExternalExaminerModerationRequest request) {
  requireExternalExaminerDependencies();
  if(externalExaminerModerations==null)
   throw new IllegalStateException("External examiner moderation storage is unavailable");
  ExternalExaminerGrant grant=verifiedExternalExaminerGrant(grantId,bearerToken);
  String scriptCode=request.scriptCode().trim();
  boolean scriptExists=examScriptCodes.findAllByInstitutionIdAndAcademicPeriodIdOrderByCreatedAtAsc(
      grant.getInstitutionId(),grant.getAcademicPeriodId()).stream()
      .anyMatch(script->script.getScriptCode().equals(scriptCode));
  if(!scriptExists)throw new IllegalArgumentException("Exam script is not part of this examiner's period");
  String decision=request.decision().trim().toUpperCase(Locale.ROOT);
  String note=request.note().trim();
  ExternalExaminerModeration existing=externalExaminerModerations
      .findByInstitutionIdAndGrantIdAndScriptCode(grant.getInstitutionId(),grantId,scriptCode).orElse(null);
  if(existing!=null) {
   if(!existing.getDecision().equals(decision)||!existing.getNote().equals(note))
    throw new IllegalArgumentException("A submitted moderation decision is immutable");
   return externalExaminerModeration(existing);
  }
  ExternalExaminerModeration moderation=new ExternalExaminerModeration(
      grantId,scriptCode,decision,note,grant.getExaminerName());
  moderation.assignInstitutionId(grant.getInstitutionId());
  externalExaminerModerations.save(moderation);
  audit.recordForInstitution(grant.getInstitutionId(),null,"EXTERNAL_EXAMINER_MODERATION",
      "EXAM_SCRIPT",scriptCode,"External examiner submitted "+decision);
  return externalExaminerModeration(moderation);
 }

 @Transactional(readOnly=true)
 public List<ExaminationDtos.ExternalExaminerModerationResponse> externalExaminerModerations(UUID grantId) {
  UUID institution=TenantContext.requireInstitutionId();
  requireExternalExaminerDependencies();
  if(externalExaminerModerations==null)
   throw new IllegalStateException("External examiner moderation storage is unavailable");
  externalExaminerGrants.findByIdAndInstitutionId(grantId,institution)
      .orElseThrow(()->new IllegalArgumentException("External examiner grant not found"));
  return externalExaminerModerations.findAllByInstitutionIdAndGrantIdOrderBySubmittedAtAsc(institution,grantId)
      .stream().map(this::externalExaminerModeration).toList();
 }

 @Transactional
 public ExaminationDtos.ExternalExaminerMarksheetSignoffResponse submitExternalExaminerMarksheetSignoff(
        UUID grantId, String bearerToken, ExaminationDtos.ExternalExaminerMarksheetSignoffRequest request) {
  requireExternalExaminerDependencies();
  if(externalExaminerMarksheetSignoffs==null)
   throw new IllegalStateException("External examiner marksheet sign-off storage is unavailable");
  ExternalExaminerGrant grant=verifiedExternalExaminerGrant(grantId,bearerToken);
  boolean courseInPeriod=examScriptCodes.findAllByInstitutionIdAndAcademicPeriodIdOrderByCreatedAtAsc(
      grant.getInstitutionId(),grant.getAcademicPeriodId()).stream()
      .anyMatch(script->script.getCourseUnitId().equals(request.courseUnitId()));
  if(!courseInPeriod)
   throw new IllegalArgumentException("Course marksheet is not part of this examiner's period");
  String decision=request.decision().trim().toUpperCase(Locale.ROOT);
  String note=request.note().trim();
  ExternalExaminerMarksheetSignoff existing=externalExaminerMarksheetSignoffs
      .findByInstitutionIdAndGrantIdAndCourseUnitId(
          grant.getInstitutionId(),grantId,request.courseUnitId()).orElse(null);
  if(existing!=null) {
   if(!existing.getDecision().equals(decision)||!existing.getNote().equals(note))
    throw new IllegalArgumentException("A signed marksheet decision is immutable");
   return externalExaminerMarksheetSignoff(existing);
  }
  ExternalExaminerMarksheetSignoff signoff=new ExternalExaminerMarksheetSignoff(
      grantId,request.courseUnitId(),decision,note,grant.getExaminerName());
  signoff.assignInstitutionId(grant.getInstitutionId());
  externalExaminerMarksheetSignoffs.save(signoff);
  audit.recordForInstitution(grant.getInstitutionId(),null,"EXTERNAL_EXAMINER_MARKSHEET_SIGNOFF",
      "COURSE_UNIT",request.courseUnitId().toString(),"External examiner signed marksheet: "+decision);
  return externalExaminerMarksheetSignoff(signoff);
 }

 @Transactional(readOnly=true)
 public List<ExaminationDtos.ExternalExaminerMarksheetSignoffResponse> externalExaminerMarksheetSignoffs(
        UUID grantId) {
  UUID institution=TenantContext.requireInstitutionId();
  requireExternalExaminerDependencies();
  if(externalExaminerMarksheetSignoffs==null)
   throw new IllegalStateException("External examiner marksheet sign-off storage is unavailable");
  externalExaminerGrants.findByIdAndInstitutionId(grantId,institution)
      .orElseThrow(()->new IllegalArgumentException("External examiner grant not found"));
  return externalExaminerMarksheetSignoffs.findAllByInstitutionIdAndGrantIdOrderBySignedAtAsc(
      institution,grantId).stream().map(this::externalExaminerMarksheetSignoff).toList();
 }

 private ExaminationDtos.ExternalExaminerMarksheetSignoffResponse externalExaminerMarksheetSignoff(
        ExternalExaminerMarksheetSignoff signoff) {
  return new ExaminationDtos.ExternalExaminerMarksheetSignoffResponse(signoff.getGrantId(),
      signoff.getCourseUnitId(),signoff.getExaminerName(),signoff.getDecision(),signoff.getNote(),
      signoff.getSignedAt());
 }

 private ExternalExaminerGrant verifiedExternalExaminerGrant(UUID grantId,String bearerToken) {
  if(bearerToken==null||bearerToken.isBlank())
   throw new org.springframework.security.access.AccessDeniedException(
       "External examiner access is invalid or expired");
  return externalExaminerGrants
      .findByIdAndTokenHashAndRevokedAtIsNullAndExpiresAtAfter(grantId,hashExternalToken(bearerToken),Instant.now())
      .orElseThrow(()->new org.springframework.security.access.AccessDeniedException(
          "External examiner access is invalid or expired"));
 }

 private ExaminationDtos.ExternalExaminerModerationResponse externalExaminerModeration(
        ExternalExaminerModeration moderation) {
  return new ExaminationDtos.ExternalExaminerModerationResponse(moderation.getGrantId(),
      moderation.getExaminerName(),moderation.getScriptCode(),moderation.getDecision(),
      moderation.getNote(),moderation.getSubmittedAt());
 }

 private String hashExternalToken(String token) {
  try {
   return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
       .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  } catch(NoSuchAlgorithmException exception) {
   throw new IllegalStateException("SHA-256 is unavailable",exception);
  }
 }

 private void requireClassificationDependencies() {
  if(classificationRules==null||programmes==null||courses==null)
   throw new IllegalStateException("Award classification dependencies are unavailable");
 }

 private void requireExternalExaminerDependencies() {
  if(externalExaminerGrants==null||examScriptCodes==null||courses==null)
   throw new IllegalStateException("External examiner access dependencies are unavailable");
 }

 private ExaminationDtos.AwardClassificationRuleResponse classificationRule(AwardClassificationRule row) {
  return new ExaminationDtos.AwardClassificationRuleResponse(row.getId(),row.getProgrammeId(),
      row.getClassification(),row.getMinimumCgpa(),row.getMaximumCgpa());
 }

 private ExaminationDtos.ExternalExaminerGrantResponse externalGrant(ExternalExaminerGrant grant) {
  return new ExaminationDtos.ExternalExaminerGrantResponse(grant.getId(),grant.getAcademicPeriodId(),
      grant.getExaminerName(),grant.getExpiresAt(),grant.getRevokedAt(),grant.getCreatedAt());
 }

 private BigDecimal weightedAverage(UUID institution,List<ExaminationDtos.ResultResponse> rows,UUID periodId) {
  if(courses==null)return rows.isEmpty()?BigDecimal.ZERO:rows.stream()
      .filter(row->row.gradePoints()!=null).map(ExaminationDtos.ResultResponse::gradePoints)
      .reduce(BigDecimal.ZERO,BigDecimal::add).divide(BigDecimal.valueOf(Math.max(1,rows.size())),3,RoundingMode.HALF_UP);
  Map<UUID,ExaminationDtos.ResultResponse> latestByCourse=new HashMap<>();
  Map<UUID,java.time.LocalDate> periodDates=new HashMap<>();
  for(ExaminationDtos.ResultResponse row:rows) {
   CourseOffering offering=offerings.findByIdAndInstitutionId(row.offeringId(),institution).orElse(null);
   if(offering==null||(periodId!=null&&!periodId.equals(offering.getAcademicPeriodId())))continue;
   UUID courseId=offering.getCourseUnitId();
   java.time.LocalDate resultDate=periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(),institution)
       .map(com.server.TIMS.academic.domain.AcademicPeriod::getStartsOn).orElse(java.time.LocalDate.MIN);
   if(periodId!=null||!periodDates.containsKey(courseId)||resultDate.isAfter(periodDates.get(courseId))) {
    latestByCourse.put(courseId,row);
    periodDates.put(courseId,resultDate);
   }
  }
  BigDecimal weighted=BigDecimal.ZERO;int credits=0;
  for(ExaminationDtos.ResultResponse row:latestByCourse.values()) {
   if(row.gradePoints()==null)continue;
   var offering=offerings.findByIdAndInstitutionId(row.offeringId(),institution).orElse(null);
   if(offering==null)continue;
   int weight=courses.findByIdAndInstitutionId(offering.getCourseUnitId(),institution)
       .map(com.server.TIMS.academic.domain.CourseUnit::getCreditUnits).orElse(0);
   if(weight<=0)continue;
   weighted=weighted.add(row.gradePoints().multiply(BigDecimal.valueOf(weight)));
   credits+=weight;
  }
  return credits==0?BigDecimal.ZERO:weighted.divide(BigDecimal.valueOf(credits),3,RoundingMode.HALF_UP);
 }

 private BigDecimal applyRetakePolicy(UUID institution,UUID studentId,
        com.server.TIMS.teaching.domain.CourseOffering currentOffering,GradingScale scale,BigDecimal newScore) {
  if(institutionalRules==null||courses==null)return newScore;
  String policy=institutionalRules.findByInstitutionId(institution)
      .map(com.server.TIMS.institutionalops.domain.InstitutionalRule::getRetakeGradePolicy)
      .orElse("REPLACE").trim().toUpperCase(Locale.ROOT);
  if("REPLACE".equals(policy))return newScore;
  BigDecimal prior=results.findAllByInstitutionIdAndStudentIdAndStatus(institution,studentId,ResultStatus.PUBLISHED)
      .stream().filter(result->offerings.findByIdAndInstitutionId(result.getOfferingId(),institution)
          .map(oldOffering->oldOffering.getCourseUnitId().equals(currentOffering.getCourseUnitId())
              &&!oldOffering.getId().equals(currentOffering.getId())).orElse(false))
      .map(CourseResult::getTotalScore).max(BigDecimal::compareTo).orElse(null);
  if(prior==null)return newScore;
  return switch(policy) {
   case "AVERAGE" -> prior.add(newScore).divide(BigDecimal.valueOf(2),3,RoundingMode.HALF_UP);
   case "CAP_PASS" -> newScore.compareTo(scale.getPassMark())>=0
       ? newScore.min(scale.getPassMark()) : newScore;
   default -> throw new IllegalArgumentException("Unsupported institutional retake grade policy: "+policy);
  };
 }

 @Transactional(readOnly=true)
 public String senateExport(UUID academicPeriodId) {
  UUID institution=TenantContext.requireInstitutionId();
  periods.findByIdAndInstitutionId(academicPeriodId,institution)
      .orElseThrow(()->new IllegalArgumentException("Academic period not found"));
  if(registrations==null||courses==null)throw new IllegalStateException("Senate export dependencies are unavailable");
  StringBuilder csv=new StringBuilder("student_id,course_code,course_title,grade,score,credits,status,senate_flag\n");
  long passes=0,failures=0,missing=0,borderline=0;
  List<com.server.TIMS.registration.domain.CourseRegistration> enrolled=registrations
      .findAllByInstitutionIdAndAcademicPeriodIdAndStatus(institution,academicPeriodId,RegistrationStatus.REGISTERED);
  for(var registration:enrolled) {
   CourseOffering offering=registration.getOfferingId()==null?offerings.findAllByInstitutionIdAndAcademicPeriodId(
       institution,academicPeriodId).stream().filter(row->row.getCourseUnitId().equals(registration.getCourseUnitId()))
       .findFirst().orElse(null):offerings.findByIdAndInstitutionId(registration.getOfferingId(),institution).orElse(null);
   CourseUnit course=courses.findByIdAndInstitutionId(registration.getCourseUnitId(),institution).orElse(null);
   if(course==null)continue;
   CourseResult result=offering==null?null:results.findByInstitutionIdAndOfferingIdAndStudentId(
       institution,offering.getId(),registration.getStudentId()).orElse(null);
   String flag;
   if(result==null||result.getStatus()!=ResultStatus.PUBLISHED){missing++;flag="MISSING_MARK";result=null;}
   else {
    boolean passed=result.isPassStatus();
    if(passed){passes++;flag="PASS";}else {failures++;flag="RETAKE";}
    GradingScale scale=scales.findByIdAndInstitutionId(result.getGradingScaleId(),institution).orElse(null);
    if(scale!=null&&result.getTotalScore().subtract(scale.getPassMark()).abs().compareTo(new BigDecimal("2.000"))<=0) {
     borderline++;flag="BORDERLINE";
    }
   }
   csv.append(registration.getStudentId()).append(',').append(csv(course.getCode())).append(',')
      .append(csv(course.getTitle())).append(',')
      .append(result==null?"":csv(result.getGrade())).append(',')
      .append(result==null?"":result.getTotalScore()).append(',')
      .append(course.getCreditUnits()).append(',')
      .append(result==null?"MISSING":result.getStatus()).append(',')
      .append(flag).append('\n');
  }
  return "# pass="+passes+";fail="+failures+";missing_marks="+missing+";borderline="+borderline+"\n"+csv;
 }
 private String csv(String value){return "\""+(value==null?"":value.replace("\"","\"\""))+"\"";}
 @Transactional public ExaminationDtos.CorrectionResponse requestCorrection(ExaminationDtos.CorrectionRequest request){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(request.courseResultId(),institution);
  if(row.getStatus()!=ResultStatus.PUBLISHED)throw new IllegalArgumentException("Only published results can be corrected");
  ResultCorrection correction=new ResultCorrection(row.getId(),request.reason().trim(),row.getTotalScore(),request.newTotal());correction.assignInstitutionId(institution);corrections.save(correction);
  audit.record(null,"REQUEST_CORRECTION","COURSE_RESULT",row.getId().toString(),"Published result correction requested");return correction(correction);
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.CorrectionResponse> pendingCorrections(){UUID institution=TenantContext.requireInstitutionId();return corrections.findAllByInstitutionId(institution).stream().map(this::correction).toList();}
 @Transactional public ExaminationDtos.CorrectionResponse decideCorrection(UUID id,ExaminationDtos.CorrectionDecision decision){
  UUID institution=TenantContext.requireInstitutionId();ResultCorrection correction=corrections.findByIdAndInstitutionId(id,institution).orElseThrow(()->new IllegalArgumentException("Correction not found"));
  UUID reviewer=actorId();
  if(decision.approved()){CourseResult row=resultRequired(correction.getCourseResultId(),institution);GradingScale scale=scales.findByIdAndInstitutionId(row.getGradingScaleId(),institution).orElseThrow(()->new IllegalArgumentException("Grading scale not found"));
   GradeBand band=bands.findAllByInstitutionIdAndGradingScaleId(institution,scale.getId()).stream().filter(r->correction.getNewTotal().compareTo(r.getMinimumScore())>=0&&correction.getNewTotal().compareTo(r.getMaximumScore())<=0).findFirst().orElseThrow(()->new IllegalArgumentException("Corrected score is outside a grade band"));
   row.applyCorrection(correction.getNewTotal(),band.getGrade(),band.getGradePoints(),band.isPassGrade());correction.approve(reviewer,decision.note().trim());}
  else correction.reject(reviewer,decision.note().trim());
  audit.record(reviewer,decision.approved()?"APPROVE_CORRECTION":"REJECT_CORRECTION","COURSE_RESULT",correction.getCourseResultId().toString(),
   "Published result correction reviewed: "+decision.note().trim());return correction(correction);
 }
 private CourseResult resultRequired(UUID id,UUID institution){CourseResult result=results.findByIdAndInstitutionId(id,institution).orElseThrow(()->new IllegalArgumentException("Course result not found"));assertOfferingScope(result.getOfferingId());return result;}
 private ExaminationDtos.ComponentResponse component(AssessmentComponent r){return new ExaminationDtos.ComponentResponse(r.getId(),r.getOfferingId(),r.getCode(),r.getName(),r.getWeight(),r.getMaximumScore(),r.getStatus());}
 private ExaminationDtos.MarkResponse mark(AssessmentMark r){return new ExaminationDtos.MarkResponse(r.getId(),r.getComponentId(),r.getStudentId(),r.getScore(),r.getStatus());}
 private ExaminationDtos.ResultResponse result(CourseResult r){return new ExaminationDtos.ResultResponse(r.getId(),r.getOfferingId(),r.getStudentId(),r.getGradingScaleId(),r.getCourseworkMark(),r.getExamMark(),r.getTotalScore(),r.getGrade(),r.getGradePoints(),r.isPassStatus(),r.getStatus(),r.getModeratedBy(),r.getModeratedAt(),r.getModerationApproved(),r.getModerationNote(),r.getApprovedBy(),r.getApprovedAt(),r.getApprovalNote());}
 private ExaminationDtos.CorrectionResponse correction(ResultCorrection r){return new ExaminationDtos.CorrectionResponse(r.getId(),r.getCourseResultId(),r.getReason(),r.getPreviousTotal(),r.getNewTotal(),r.getStatus(),r.getReviewedBy(),r.getReviewedAt(),r.getReviewNote());}
 private UUID actorId(){
  Object principal=SecurityContextHolder.getContext().getAuthentication()==null?null:SecurityContextHolder.getContext().getAuthentication().getPrincipal();
  if(principal instanceof TenantUserDetails user)return user.getUserId();
  throw new IllegalStateException("Authenticated examination reviewer is required");
 }
}
