package com.server.TIMS.academic.api;

import com.server.TIMS.academic.application.AcademicService;
import com.server.TIMS.academic.application.AcademicUnitService;
import com.server.TIMS.academic.application.AcademicPolicyService;
import com.server.TIMS.academic.application.AcademicOverviewService;
import com.server.TIMS.academic.domain.AcademicUnitType;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/academics")
public class AcademicController {
    private final AcademicService academicService;
    private final AcademicUnitService academicUnitService;
    private final AcademicPolicyService academicPolicyService;
    private final AcademicOverviewService academicOverviewService;

    public AcademicController(AcademicService academicService, AcademicUnitService academicUnitService,
                              AcademicPolicyService academicPolicyService, AcademicOverviewService academicOverviewService) {
        this.academicService = academicService;
        this.academicUnitService = academicUnitService;
        this.academicPolicyService = academicPolicyService;
        this.academicOverviewService = academicOverviewService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('academic:read')")
    public AcademicDtos.InstitutionOverviewResponse institutionOverview() {
        return academicOverviewService.currentInstitutionOverview();
    }

    @GetMapping("/records/{type}/{id}/student-count")
    @PreAuthorize("hasAuthority('academic:read')")
    public AcademicDtos.AcademicRecordStudentCountResponse academicRecordStudentCount(
            @PathVariable String type, @PathVariable UUID id) {
        return academicOverviewService.studentCount(type, id);
    }

    @PostMapping("/programmes")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.ProgrammeResponse createProgramme(@Valid @RequestBody AcademicDtos.CreateProgrammeRequest request) {
        return academicService.createProgramme(request);
    }

    @PutMapping("/programmes/{id}")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.ProgrammeResponse updateProgramme(@PathVariable UUID id,
                                                           @Valid @RequestBody AcademicDtos.CreateProgrammeRequest request) {
        return academicService.updateProgramme(id, request);
    }

    @GetMapping("/programmes")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.ProgrammeResponse> programmes() {
        return academicService.programmes();
    }

    @PatchMapping("/programmes/{id}/status")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.ProgrammeResponse changeProgrammeStatus(@PathVariable UUID id,
            @Valid @RequestBody AcademicDtos.AcademicUnitStatusRequest request) {
        return academicService.changeProgrammeStatus(id, request.active());
    }

    @PostMapping("/courses")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.CourseResponse createCourse(@Valid @RequestBody AcademicDtos.CreateCourseRequest request) {
        return academicService.createCourse(request);
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.CourseResponse updateCourse(@PathVariable UUID id,
            @Valid @RequestBody AcademicDtos.CreateCourseRequest request) {
        return academicService.updateCourse(id, request);
    }

    @PatchMapping("/courses/{id}/status")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.CourseResponse changeCourseStatus(@PathVariable UUID id,
            @Valid @RequestBody AcademicDtos.AcademicUnitStatusRequest request) {
        return academicService.changeCourseStatus(id, request.active());
    }

    @GetMapping("/courses")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.CourseResponse> courses(@RequestParam(required = false) UUID programmeId) {
        return academicService.courses(programmeId);
    }

    @PostMapping("/periods")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.PeriodResponse createPeriod(@Valid @RequestBody AcademicDtos.CreatePeriodRequest request) {
        return academicService.createPeriod(request);
    }

    @GetMapping("/periods")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.PeriodResponse> periods() {
        return academicService.periods();
    }

    @PostMapping("/periods/{id}/activate")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.PeriodResponse activatePeriod(@PathVariable UUID id) {
        return academicService.activatePeriod(id);
    }

    @GetMapping("/academic-units")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.AcademicUnitResponse> academicUnits(
        @RequestParam(required = false) AcademicUnitType type) {
        return academicUnitService.list(type);
    }

    @PostMapping("/academic-units")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.AcademicUnitResponse createAcademicUnit(
        @Valid @RequestBody AcademicDtos.AcademicUnitRequest request) {
        return academicUnitService.create(request);
    }

    @PutMapping("/academic-units/{id}")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.AcademicUnitResponse updateAcademicUnit(
        @PathVariable UUID id, @Valid @RequestBody AcademicDtos.AcademicUnitUpdateRequest request) {
        return academicUnitService.update(id, request);
    }

    @PatchMapping("/academic-units/{id}/status")
    @PreAuthorize("hasAnyAuthority('academic:write', 'dean:dashboard', 'hod:dashboard')")
    public AcademicDtos.AcademicUnitResponse changeAcademicUnitStatus(
        @PathVariable UUID id, @Valid @RequestBody AcademicDtos.AcademicUnitStatusRequest request) {
        return academicUnitService.changeStatus(id, request.active());
    }

    @GetMapping("/curricula")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.CurriculumResponse> curricula() {
        return academicPolicyService.curricula();
    }

    @PostMapping("/curricula")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.CurriculumResponse createCurriculum(@Valid @RequestBody AcademicDtos.CreateCurriculumRequest request) {
        return academicPolicyService.createCurriculum(request);
    }

    @PostMapping("/curricula/{id}/publish")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.CurriculumResponse publishCurriculum(@PathVariable UUID id) {
        return academicPolicyService.publishCurriculum(id);
    }

    @PostMapping("/curricula/{id}/archive")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.CurriculumResponse archiveCurriculum(@PathVariable UUID id) {
        return academicPolicyService.archiveCurriculum(id);
    }

    @GetMapping("/courses/{id}/prerequisites")
    @PreAuthorize("hasAuthority('academic:read')")
    public AcademicDtos.PrerequisiteResponse prerequisites(@PathVariable UUID id) {
        return academicPolicyService.prerequisites(id);
    }

    @PutMapping("/courses/{id}/prerequisites")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.PrerequisiteResponse replacePrerequisites(@PathVariable UUID id,
                                                                  @Valid @RequestBody AcademicDtos.PrerequisiteRequest request) {
        return academicPolicyService.replacePrerequisites(id, request);
    }

    @GetMapping("/courses/{id}/corequisites")
    @PreAuthorize("hasAuthority('academic:read')")
    public AcademicDtos.CorequisiteResponse corequisites(@PathVariable UUID id) {
        return academicPolicyService.corequisites(id);
    }

    @PutMapping("/courses/{id}/corequisites")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.CorequisiteResponse replaceCorequisites(@PathVariable UUID id,
            @Valid @RequestBody AcademicDtos.CorequisiteRequest request) {
        return academicPolicyService.replaceCorequisites(id, request);
    }

    @GetMapping("/students/{studentId}/degree-audit")
    @PreAuthorize("hasAuthority('academic:read')")
    public AcademicDtos.CurriculumAuditResponse degreeAudit(@PathVariable UUID studentId) {
        return academicPolicyService.degreeAudit(studentId);
    }

    @GetMapping("/grading-scales")
    @PreAuthorize("hasAuthority('academic:read')")
    public List<AcademicDtos.GradingScaleResponse> gradingScales() {
        return academicPolicyService.gradingScales();
    }

    @PostMapping("/grading-scales")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.GradingScaleResponse createGradingScale(@Valid @RequestBody AcademicDtos.CreateGradingScaleRequest request) {
        return academicPolicyService.createGradingScale(request);
    }

    @PutMapping("/grading-scales/{id}")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.GradingScaleResponse updateGradingScale(@PathVariable UUID id,
                                                                @Valid @RequestBody AcademicDtos.CreateGradingScaleRequest request) {
        return academicPolicyService.updateGradingScale(id, request);
    }

    @PatchMapping("/grading-scales/{id}/status")
    @PreAuthorize("hasAuthority('academic:write')")
    public AcademicDtos.GradingScaleResponse changeGradingScaleStatus(@PathVariable UUID id,
                                                                      @Valid @RequestBody AcademicDtos.AcademicUnitStatusRequest request) {
        return academicPolicyService.changeGradingScaleStatus(id, request.active());
    }
}
