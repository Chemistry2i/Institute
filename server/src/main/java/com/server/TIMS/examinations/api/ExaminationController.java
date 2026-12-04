package com.server.TIMS.examinations.api;
import com.server.TIMS.examinations.application.ExaminationService;
import jakarta.validation.Valid;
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
 @PostMapping("/results/{id}/moderate") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ResultResponse moderate(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ModerationDecision decision){return service.moderate(id,decision);}
 @PostMapping("/results/{id}/approve") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ResultResponse approve(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.ApprovalDecision decision){return service.approve(id,decision);}
 @PostMapping("/results/{id}/publish") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.ResultResponse publish(@PathVariable UUID id){return service.publish(id);}
 @GetMapping("/students/{id}/transcript") @PreAuthorize("hasAuthority('examinations:read')") public ExaminationDtos.TranscriptResponse transcript(@PathVariable UUID id){return service.transcript(id);}
 @GetMapping(value="/senate-pack", produces="text/csv")
 @PreAuthorize("hasAnyAuthority('examinations:read','examinations:approve','governance:read','reports:read')")
 public String senatePack(@RequestParam UUID academicPeriodId){return service.senateExport(academicPeriodId);}
 @GetMapping("/corrections") @PreAuthorize("hasAuthority('examinations:read')") public List<ExaminationDtos.CorrectionResponse> corrections(){return service.pendingCorrections();}
 @PostMapping("/corrections") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.CorrectionResponse correction(@Valid @RequestBody ExaminationDtos.CorrectionRequest request){return service.requestCorrection(request);}
 @PostMapping("/corrections/{id}/decision") @PreAuthorize("hasAuthority('examinations:write')") public ExaminationDtos.CorrectionResponse decideCorrection(@PathVariable UUID id,@Valid @RequestBody ExaminationDtos.CorrectionDecision decision){return service.decideCorrection(id,decision);}
}
