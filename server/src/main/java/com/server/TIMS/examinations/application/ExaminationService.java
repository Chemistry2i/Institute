package com.server.TIMS.examinations.application;
import com.server.TIMS.academic.domain.GradeBand;
import com.server.TIMS.academic.domain.GradingScale;
import com.server.TIMS.academic.repository.GradeBandRepository;
import com.server.TIMS.academic.repository.GradingScaleRepository;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.domain.*;
import com.server.TIMS.examinations.repository.*;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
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
 private com.server.TIMS.academic.repository.ProgrammeRepository programmes;
 public ExaminationService(AssessmentComponentRepository components,AssessmentMarkRepository marks,CourseResultRepository results,
                           ResultCorrectionRepository corrections,CourseOfferingRepository offerings,StudentRepository students,
                           GradingScaleRepository scales,GradeBandRepository bands,AcademicPeriodRepository periods,AuditService audit){
  this.components=components;this.marks=marks;this.results=results;this.corrections=corrections;this.offerings=offerings;
  this.students=students;this.scales=scales;this.bands=bands;this.periods=periods;this.audit=audit;
 }
 @org.springframework.beans.factory.annotation.Autowired(required=false)
 public void setGovernanceDependencies(com.server.TIMS.governance.application.OrganisationalScopeService scopeService,
                                       com.server.TIMS.academic.repository.ProgrammeRepository programmes){
  this.scopeService=scopeService;this.programmes=programmes;
 }
 @Transactional(readOnly=true) public ExaminationDtos.DashboardSummaryResponse dashboardSummary(){
  UUID institution=TenantContext.requireInstitutionId();
  return new ExaminationDtos.DashboardSummaryResponse(
   components.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.ComponentStatusCount(row.getStatus(),row.getCount())).toList(),
   marks.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.MarkStatusCount(row.getStatus(),row.getCount())).toList(),
   results.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.ResultStatusCount(row.getStatus(),row.getCount())).toList(),
   corrections.dashboardCounts(institution).stream()
    .map(row->new ExaminationDtos.CorrectionStatusCount(row.getStatus(),row.getCount())).toList());
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.ComponentResponse> components(UUID offeringId){UUID institution=TenantContext.requireInstitutionId();return components.findAllByInstitutionIdAndOfferingId(institution,offeringId).stream().map(this::component).toList();}
 @Transactional public ExaminationDtos.ComponentResponse createComponent(ExaminationDtos.ComponentRequest request){
  UUID institution=TenantContext.requireInstitutionId();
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
  if(component.getStatus()!=AssessmentStatus.DRAFT)throw new IllegalArgumentException("Marks can only be entered for draft assessment components");
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(component.getOfferingId(),institution).orElse(null);
  UUID actor=actorId();
  if(offering!=null&&actor!=null&&offering.getAssignedStaffId()!=null&&!offering.getAssignedStaffId().equals(actor)&&!hasExamOversightAuthority()){
   throw new org.springframework.security.access.AccessDeniedException("Lecturers can only enter marks for their assigned course offerings");
  }
  if(request.score().compareTo(BigDecimal.ZERO)<0||request.score().compareTo(component.getMaximumScore())>0)throw new IllegalArgumentException("Mark is outside the component maximum");
  students.findByIdAndInstitutionId(request.studentId(),institution).orElseThrow(()->new IllegalArgumentException("Student not found"));
  AssessmentMark row=marks.findByInstitutionIdAndComponentIdAndStudentIdForUpdate(institution,componentId,request.studentId()).orElse(null);
  if(row==null){row=new AssessmentMark(componentId,request.studentId(),request.score(),null);row.assignInstitutionId(institution);marks.save(row);}
  else row.setScore(request.score());
  audit.record(null,"RECORD","ASSESSMENT_MARK",row.getId().toString(),"Assessment mark recorded");return mark(row);
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.MarkResponse> marks(UUID componentId){UUID institution=TenantContext.requireInstitutionId();return marks.findAllByInstitutionIdAndComponentId(institution,componentId).stream().map(this::mark).toList();}
 @Transactional public ExaminationDtos.MarkResponse submitMark(UUID markId){
  UUID institution=TenantContext.requireInstitutionId();
  AssessmentMark initial=marks.findByIdAndInstitutionId(markId,institution).orElseThrow(()->new IllegalArgumentException("Assessment mark not found"));
  AssessmentComponent component=components.findByIdAndInstitutionIdForUpdate(initial.getComponentId(),institution)
   .orElseThrow(()->new IllegalArgumentException("Assessment component not found"));
  if(component.getStatus()!=AssessmentStatus.DRAFT)throw new IllegalArgumentException("Only draft assessment components accept mark submissions");
  AssessmentMark row=marks.findByIdAndInstitutionIdForUpdate(markId,institution).orElseThrow(()->new IllegalArgumentException("Assessment mark not found"));row.submit();
  audit.record(null,"SUBMIT","ASSESSMENT_MARK",markId.toString(),"Assessment mark submitted");return mark(row);
 }
 @Transactional public ExaminationDtos.ComponentResponse submitComponent(UUID componentId){
  UUID institution=TenantContext.requireInstitutionId();
  AssessmentComponent row=components.findByIdAndInstitutionIdForUpdate(componentId,institution).orElseThrow(()->new IllegalArgumentException("Assessment component not found"));
  row.submit();audit.record(null,"SUBMIT","ASSESSMENT_COMPONENT",componentId.toString(),"Assessment component submitted");
  return component(row);
 }
 @Transactional public ExaminationDtos.ResultResponse calculateResult(ExaminationDtos.ResultRequest request){
  UUID institution=TenantContext.requireInstitutionId();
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
  row.submit();
  audit.record(actorId(),"SUBMIT_RESULT","COURSE_RESULT",id.toString(),"Course result submitted for HOD verification");
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse hodVerify(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  assertOfferingUnitScope(row.getOfferingId(),institution);
  row.hodVerify(actorId(),decision.note().trim());
  audit.record(actorId(),"HOD_VERIFY","COURSE_RESULT",id.toString(),"Course result verified by HOD: "+decision.note().trim());
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse returnForCorrection(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  assertOfferingUnitScope(row.getOfferingId(),institution);
  row.returnForCorrection(actorId(),decision.note().trim());
  audit.record(actorId(),"RETURN_FOR_CORRECTION","COURSE_RESULT",id.toString(),"Course result returned for correction: "+decision.note().trim());
  return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse deanReview(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  assertOfferingUnitScope(row.getOfferingId(),institution);
  row.deanReview(actorId(),decision.note().trim());
  audit.record(actorId(),"DEAN_REVIEW","COURSE_RESULT",id.toString(),"Course result reviewed by Dean: "+decision.note().trim());
  return result(row);
 }
 private void assertOfferingUnitScope(UUID offeringId,UUID institution){
  if(scopeService==null||programmes==null)return;
  com.server.TIMS.teaching.domain.CourseOffering offering=offerings.findByIdAndInstitutionId(offeringId,institution).orElse(null);
  if(offering==null)return;
  programmes.findByIdAndInstitutionId(offering.getProgrammeId(),institution)
   .ifPresent(prog->scopeService.assertCanAccessUnit(prog.getDepartmentId()));
 }
 private boolean hasExamOversightAuthority(){
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null)return false;
  return auth.getAuthorities().stream().anyMatch(a->Set.of("examinations:moderate","examinations:approve","administration:manage","ROLE_SUPER_ADMINISTRATOR").contains(a.getAuthority()));
 }
 @Transactional public ExaminationDtos.ResultResponse moderate(UUID id,ExaminationDtos.ModerationDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  row.moderate(actorId(),decision.note().trim(),decision.approved());
  audit.record(actorId(),decision.approved()?"MODERATE":"RETURN_MODERATION","COURSE_RESULT",id.toString(),
   "Course result moderation decision: "+decision.note().trim());return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse approve(UUID id,ExaminationDtos.ApprovalDecision decision){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);
  row.approve(actorId(),decision.note().trim());
  audit.record(actorId(),"APPROVE","COURSE_RESULT",id.toString(),"Course result approved: "+decision.note().trim());return result(row);
 }
 @Transactional public ExaminationDtos.ResultResponse publish(UUID id){
  UUID institution=TenantContext.requireInstitutionId();CourseResult row=resultRequired(id,institution);row.publish();audit.record(null,"PUBLISH","COURSE_RESULT",id.toString(),"Course result published");return result(row);
 }
 @Transactional(readOnly=true) public List<ExaminationDtos.ResultResponse> offeringResults(UUID offeringId){UUID institution=TenantContext.requireInstitutionId();return results.findAllByInstitutionIdAndOfferingId(institution,offeringId).stream().map(this::result).toList();}
 @Transactional(readOnly=true) public ExaminationDtos.TranscriptResponse transcript(UUID studentId){
  UUID institution=TenantContext.requireInstitutionId();students.findByIdAndInstitutionId(studentId,institution).orElseThrow(()->new IllegalArgumentException("Student not found"));
  List<ExaminationDtos.ResultResponse> published=results.findAllByInstitutionIdAndStudentIdAndStatus(institution,studentId,ResultStatus.PUBLISHED).stream().map(this::result).toList();
  BigDecimal average=published.isEmpty()?BigDecimal.ZERO:published.stream().map(ExaminationDtos.ResultResponse::gradePoints).filter(Objects::nonNull).map(v->v).reduce(BigDecimal.ZERO,BigDecimal::add).divide(new BigDecimal(Math.max(1,published.size())),3,RoundingMode.HALF_UP);
  boolean pass=published.isEmpty()?false:published.stream().allMatch(ExaminationDtos.ResultResponse::passStatus);
  return new ExaminationDtos.TranscriptResponse(studentId,average,average,pass?"ELIGIBLE_FOR_PROGRESSION":"NOT_ELIGIBLE",published);
 }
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
 private CourseResult resultRequired(UUID id,UUID institution){return results.findByIdAndInstitutionId(id,institution).orElseThrow(()->new IllegalArgumentException("Course result not found"));}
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
