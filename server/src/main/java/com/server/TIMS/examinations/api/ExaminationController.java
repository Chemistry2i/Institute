package com.server.TIMS.examinations.api;
import com.server.TIMS.examinations.application.ExaminationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/examinations")
public class ExaminationController {
 private final ExaminationService service;
 public ExaminationController(ExaminationService service){this.service=service;}
 @GetMapping("/dashboard-summary") @PreAuthorize("hasAuthority('examinations:read')")
 public ExaminationDtos.DashboardSummaryResponse dashboardSummary(){return service.dashboardSummary();}
 @GetMapping("/components") @PreAuthorize("hasAuthority('examinations:read')") public List<ExaminationDtos.ComponentResponse> components(@RequestParam UUID offeringId){return service.components(offeringId);}
 @PostMapping("/components") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ComponentResponse createComponent(@Valid @RequestBody ExaminationDtos.ComponentRequest request){return service.createComponent(request);}
 @PostMapping("/components/{id}/submit") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ComponentResponse submitComponent(@PathVariable UUID id){return service.submitComponent(id);}
 @GetMapping("/components/{id}/marks") @PreAuthorize("hasAuthority('examinations:read')") public List<ExaminationDtos.MarkResponse> marks(@PathVariable UUID id){return service.marks(id);}
 @PostMapping("/components/{id}/marks") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.MarkResponse recordMark(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.MarkRequest request){return service.recordMark(id,request);}
 @PostMapping("/marks/{id}/submit") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.MarkResponse submitMark(@PathVariable UUID id){return service.submitMark(id);}
 @PostMapping("/results/calculate") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ResultResponse calculate(@Valid @RequestBody ExaminationDtos.ResultRequest request){return service.calculateResult(request);}
 @GetMapping("/offerings/{id}/results") @PreAuthorize("hasAuthority('examinations:read')") public List<ExaminationDtos.ResultResponse> offeringResults(@PathVariable UUID id){return service.offeringResults(id);}
 @PostMapping("/results/{id}/submit") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ResultResponse submitResult(@PathVariable UUID id){return service.submitResult(id);}
 @PostMapping("/results/{id}/hod-verify") @PreAuthorize("hasAnyAuthority('examinations:moderate','governance:approve','examinations:write')") public ExaminationDtos.ResultResponse hodVerify(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ApprovalDecision decision){return service.hodVerify(id,decision);}
 @PostMapping("/results/{id}/return") @PreAuthorize("hasAnyAuthority('examinations:moderate','governance:approve','examinations:write')") public ExaminationDtos.ResultResponse returnForCorrection(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ApprovalDecision decision){return service.returnForCorrection(id,decision);}
 @PostMapping("/results/{id}/dean-review") @PreAuthorize("hasAnyAuthority('examinations:moderate','governance:approve','examinations:write')") public ExaminationDtos.ResultResponse deanReview(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ApprovalDecision decision){return service.deanReview(id,decision);}
 @PostMapping("/results/{id}/moderate") @PreAuthorize("hasAnyAuthority('examinations:moderate','examinations:write')") public ExaminationDtos.ResultResponse moderate(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ModerationDecision decision){return service.moderate(id,decision);}
 @PostMapping("/results/{id}/approve") @PreAuthorize("hasAnyAuthority('examinations:approve','examinations:institution:manage','administration:manage')") public ExaminationDtos.ResultResponse approve(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ApprovalDecision decision){return service.approve(id,decision);}
 @PostMapping("/results/{id}/publish") @PreAuthorize("hasAnyAuthority('examinations:publish','administration:manage')") public ExaminationDtos.ResultResponse publish(@PathVariable UUID id){return service.publish(id);}
 @GetMapping("/students/{id}/transcript") @PreAuthorize("hasAuthority('examinations:read')") public ExaminationDtos.TranscriptResponse transcript(@PathVariable UUID id){return service.transcript(id);}
 @GetMapping("/students/{id}/award-classification") @PreAuthorize("hasAuthority('examinations:read')")
 public ExaminationDtos.AwardClassificationResponse awardClassification(@PathVariable UUID id){return service.awardClassification(id);}
 @GetMapping("/programmes/{programmeId}/award-classification-rules") @PreAuthorize("hasAuthority('examinations:read')")
 public List<ExaminationDtos.AwardClassificationRuleResponse> awardClassificationRules(@PathVariable UUID programmeId){
  return service.awardClassificationRules(programmeId);
 }
 @PutMapping("/programmes/{programmeId}/award-classification-rules") @PreAuthorize("hasAuthority('examinations:write')")
 public List<ExaminationDtos.AwardClassificationRuleResponse> replaceAwardClassificationRules(
  @PathVariable UUID programmeId,@Valid @RequestBody ExaminationDtos.AwardClassificationRulesRequest request){
  return service.replaceAwardClassificationRules(programmeId,request);
 }
 @PostMapping("/external-examiner-grants") @PreAuthorize("hasAnyAuthority('examinations:write','governance:approve')")
 public ResponseEntity<ExaminationDtos.ExternalExaminerGrantIssuedResponse> issueExternalExaminerGrant(
  @Valid @RequestBody ExaminationDtos.ExternalExaminerGrantRequest request){
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.issueExternalExaminerGrant(request));
 }
 @GetMapping("/external-examiner-grants") @PreAuthorize("hasAnyAuthority('examinations:read','governance:read')")
 public List<ExaminationDtos.ExternalExaminerGrantResponse> externalExaminerGrants(){return service.externalExaminerGrants();}
 @PostMapping("/external-examiner-grants/{id}/revoke")
 @PreAuthorize("hasAnyAuthority('examinations:write','governance:approve')")
 public ExaminationDtos.ExternalExaminerGrantResponse revokeExternalExaminerGrant(@PathVariable UUID id){
  return service.revokeExternalExaminerGrant(id);
 }
 @GetMapping("/external/{grantId}/scripts")
 public ResponseEntity<ExaminationDtos.ExternalExaminerScriptResponse> externalExaminerScripts(
  @PathVariable UUID grantId,@RequestHeader(name="Authorization",required=false) String authorization){
  String token=authorization!=null&&authorization.startsWith("Bearer ")
      ?authorization.substring(7).trim():null;
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.externalExaminerScripts(grantId,token));
 }
 @PostMapping("/external/{grantId}/moderations")
 public ResponseEntity<ExaminationDtos.ExternalExaminerModerationResponse> submitExternalExaminerModeration(
  @PathVariable UUID grantId,@RequestHeader(name="Authorization",required=false) String authorization,
  @Valid @RequestBody ExaminationDtos.ExternalExaminerModerationRequest request){
  String token=authorization!=null&&authorization.startsWith("Bearer ")
      ?authorization.substring(7).trim():null;
  return ResponseEntity.ok().cacheControl(CacheControl.noStore())
      .body(service.submitExternalExaminerModeration(grantId,token,request));
 }
 @PostMapping("/external/{grantId}/marksheets/signoff")
 public ResponseEntity<ExaminationDtos.ExternalExaminerMarksheetSignoffResponse> submitMarksheetSignoff(
  @PathVariable UUID grantId,@RequestHeader(name="Authorization",required=false) String authorization,
  @Valid @RequestBody ExaminationDtos.ExternalExaminerMarksheetSignoffRequest request){
  String token=authorization!=null&&authorization.startsWith("Bearer ")
      ?authorization.substring(7).trim():null;
  return ResponseEntity.ok().cacheControl(CacheControl.noStore())
      .body(service.submitExternalExaminerMarksheetSignoff(grantId,token,request));
 }
 @GetMapping("/external-examiner-grants/{grantId}/marksheet-signoffs")
 @PreAuthorize("hasAnyAuthority('examinations:read','governance:read')")
 public List<ExaminationDtos.ExternalExaminerMarksheetSignoffResponse> externalExaminerMarksheetSignoffs(
  @PathVariable UUID grantId){
  return service.externalExaminerMarksheetSignoffs(grantId);
 }
 @GetMapping("/external-examiner-grants/{grantId}/moderations")
 @PreAuthorize("hasAnyAuthority('examinations:read','governance:read')")
 public List<ExaminationDtos.ExternalExaminerModerationResponse> externalExaminerModerations(
  @PathVariable UUID grantId){
  return service.externalExaminerModerations(grantId);
 }
 @GetMapping(value="/senate-pack", produces="text/csv")
 @PreAuthorize("hasAnyAuthority('examinations:read','examinations:approve','governance:read','reports:read')")
 public String senatePack(@RequestParam UUID academicPeriodId){return service.senateExport(academicPeriodId);}
 @GetMapping("/corrections") @PreAuthorize("hasAuthority('examinations:read')") public List<ExaminationDtos.CorrectionResponse> corrections(){return service.pendingCorrections();}
 @PostMapping("/corrections") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.CorrectionResponse correction(@Valid @RequestBody ExaminationDtos.CorrectionRequest request){return service.requestCorrection(request);}
 @PostMapping("/corrections/{id}/decision") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.CorrectionResponse decideCorrection(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.CorrectionDecision decision){return service.decideCorrection(id,decision);}
}
