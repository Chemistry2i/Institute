package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.application.OrganisationalScopeService;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AcademicService {
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final AcademicUnitRepository units;
    private final AuditService auditService;
    private final OrganisationalScopeService scopeService;

    public AcademicService(ProgrammeRepository programmes, CourseUnitRepository courses, AcademicPeriodRepository periods,
                           AcademicUnitRepository units, AuditService auditService,
                           OrganisationalScopeService scopeService) {
        this.programmes = programmes;
        this.courses = courses;
        this.periods = periods;
        this.units = units;
        this.auditService = auditService;
        this.scopeService = scopeService;
    }

    @Transactional
    public AcademicDtos.ProgrammeResponse createProgramme(AcademicDtos.CreateProgrammeRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        assertDepartmentInScope(scope, request.departmentId());
        String code = request.code().trim();
        if (programmes.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("Programme code is already in use");
        }
        String faculty = facultyName(institutionId, request.departmentId(), request.faculty());
        Programme programme = new Programme(code, request.name().trim(), faculty, request.durationYears(),
            request.totalCredits(), request.departmentId());
        programme.assignInstitutionId(institutionId);
        programmes.save(programme);
        auditService.record(null, "CREATE", "PROGRAMME", programme.getId().toString(), "Programme created");
        return toResponse(programme);
    }

    @Transactional
    public AcademicDtos.ProgrammeResponse updateProgramme(UUID id, AcademicDtos.CreateProgrammeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Programme programme = programmes.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        assertProgrammeInScope(scope, programme);
        boolean programmeOnlyScope = scope.accessibleProgrammes().contains(programme.getId())
            && scope.accessibleUnits().stream().noneMatch(unit -> unit.id().equals(programme.getDepartmentId()));
        if (!scope.unrestricted() && programmeOnlyScope
            && !java.util.Objects.equals(programme.getDepartmentId(), request.departmentId())) {
            throw new AccessDeniedException("A programme-scoped coordinator cannot move the programme to another department");
        }
        if (!(programmeOnlyScope && java.util.Objects.equals(programme.getDepartmentId(), request.departmentId()))) {
            assertDepartmentInScope(scope, request.departmentId());
        }
        if (!programme.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Programme codes cannot be changed");
        }
        String faculty = facultyName(institutionId, request.departmentId(), request.faculty());
        var before = AuditService.snapshot(
            "name", programme.getName(),
            "faculty", programme.getFaculty(),
            "durationYears", programme.getDurationYears(),
            "totalCredits", programme.getTotalCredits(),
            "departmentId", programme.getDepartmentId());
        programme.update(request.name().trim(), faculty, request.durationYears(), request.totalCredits(), request.departmentId());
        var after = AuditService.snapshot(
            "name", programme.getName(),
            "faculty", programme.getFaculty(),
            "durationYears", programme.getDurationYears(),
            "totalCredits", programme.getTotalCredits(),
            "departmentId", programme.getDepartmentId());
        auditService.recordChanges(null, "UPDATE", "PROGRAMME", id.toString(),
            "Programme updated", before, after);
        return toResponse(programme);
    }

    @Transactional
    public AcademicDtos.ProgrammeResponse changeProgrammeStatus(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Programme programme = programmes.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        assertProgrammeInScope(scopeService.currentScope(), programme);
        programme.changeStatus(active);
        auditService.record(null, active ? "ACTIVATE" : "DEACTIVATE", "PROGRAMME", id.toString(),
            "Programme status changed");
        return toResponse(programme);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.ProgrammeResponse> programmes() {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        List<Programme> rows = scope.unrestricted()
            ? programmes.findAllByInstitutionId(institutionId)
            : scope.accessibleProgrammes().isEmpty() ? List.of()
                : programmes.findAllByInstitutionIdAndIdIn(institutionId, scope.accessibleProgrammes());
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AcademicDtos.CourseResponse createCourse(AcademicDtos.CreateCourseRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        String code = request.code().trim();
        if (courses.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("Course unit code is already in use");
        }
        Programme programme = programmes.findByIdAndInstitutionId(request.programmeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        scopeService.assertCanAccessProgramme(programme.getId());
        if (!programme.isActive()) throw new IllegalArgumentException("Programme is inactive");
        CourseUnit course = new CourseUnit(code, request.title().trim(), request.creditUnits(), request.programmeId());
        course.assignInstitutionId(institutionId);
        courses.save(course);
        auditService.record(null, "CREATE", "COURSE_UNIT", course.getId().toString(), "Course unit created");
        return toResponse(course);
    }

    @Transactional
    public AcademicDtos.CourseResponse updateCourse(UUID id, AcademicDtos.CreateCourseRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseUnit course = courses.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        if (!course.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Course unit codes cannot be changed");
        }
        Programme programme = programmes.findByIdAndInstitutionId(request.programmeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        assertProgrammeInScope(scope, programme);
        if (!course.getProgrammeId().equals(programme.getId())) {
            Programme currentProgramme = programmes.findByIdAndInstitutionId(course.getProgrammeId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Course unit programme not found"));
            assertProgrammeInScope(scope, currentProgramme);
        }
        if (!programme.isActive()) throw new IllegalArgumentException("Programme is inactive");
        var before = AuditService.snapshot(
            "title", course.getTitle(),
            "creditUnits", course.getCreditUnits(),
            "programmeId", course.getProgrammeId());
        course.update(request.title().trim(), request.creditUnits(), request.programmeId());
        var after = AuditService.snapshot(
            "title", course.getTitle(),
            "creditUnits", course.getCreditUnits(),
            "programmeId", course.getProgrammeId());
        auditService.recordChanges(null, "UPDATE", "COURSE_UNIT", id.toString(),
            "Course unit updated", before, after);
        return toResponse(course);
    }

    @Transactional
    public AcademicDtos.CourseResponse changeCourseStatus(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseUnit course = courses.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        Programme programme = programmes.findByIdAndInstitutionId(course.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit programme not found"));
        assertProgrammeInScope(scopeService.currentScope(), programme);
        course.changeStatus(active);
        auditService.record(null, active ? "ACTIVATE" : "DEACTIVATE", "COURSE_UNIT", id.toString(),
            "Course unit status changed");
        return toResponse(course);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.CourseResponse> courses(UUID programmeId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        if (scope.unrestricted()) {
            List<CourseUnit> rows = programmeId == null
                ? courses.findAllByInstitutionId(institutionId)
                : courses.findAllByInstitutionIdAndProgrammeIdIn(institutionId, List.of(programmeId));
            return rows.stream().map(this::toResponse).toList();
        }
        if (programmeId != null) {
            scopeService.assertCanAccessProgramme(programmeId);
            return courses.findAllByInstitutionIdAndProgrammeIdIn(institutionId, List.of(programmeId))
                .stream().map(this::toResponse).toList();
        }
        if (scope.accessibleProgrammes().isEmpty()) return List.of();
        return courses.findAllByInstitutionIdAndProgrammeIdIn(institutionId, scope.accessibleProgrammes())
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AcademicDtos.PeriodResponse createPeriod(AcademicDtos.CreatePeriodRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (periods.existsByInstitutionIdAndAcademicYearAndSemester(institutionId, request.academicYear(), request.semester())) {
            throw new IllegalArgumentException("Academic period already exists");
        }
        if (request.active()) periods.findAllByInstitutionIdAndActiveTrue(institutionId).forEach(AcademicPeriod::deactivate);
        AcademicPeriod period = new AcademicPeriod(request.academicYear(), request.semester(), request.startsOn(), request.endsOn(), request.active());
        period.setRegistrationWindow(request.registrationOpensOn(), request.registrationClosesOn());
        period.assignInstitutionId(institutionId);
        periods.save(period);
        auditService.record(null, "CREATE", "ACADEMIC_PERIOD", period.getId().toString(), "Academic period created");
        return toResponse(period);
    }

    @Transactional
    public AcademicDtos.PeriodResponse activatePeriod(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AcademicPeriod period = periods.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        periods.findAllByInstitutionIdAndActiveTrue(institutionId).forEach(AcademicPeriod::deactivate);
        period.activate();
        auditService.record(null, "ACTIVATE", "ACADEMIC_PERIOD", id.toString(), "Academic period activated");
        return toResponse(period);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.PeriodResponse> periods() {
        return periods.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream().map(this::toResponse).toList();
    }

    private AcademicDtos.ProgrammeResponse toResponse(Programme programme) {
        return new AcademicDtos.ProgrammeResponse(programme.getId(), programme.getCode(), programme.getName(),
            programme.getFaculty(), programme.getDepartmentId(), programme.getDurationYears(),
            programme.getTotalCredits(), programme.isActive());
    }

    private AcademicDtos.CourseResponse toResponse(CourseUnit course) {
        return new AcademicDtos.CourseResponse(course.getId(), course.getCode(), course.getTitle(), course.getCreditUnits(), course.getProgrammeId(), course.isActive());
    }

    private AcademicDtos.PeriodResponse toResponse(AcademicPeriod period) {
        return new AcademicDtos.PeriodResponse(period.getId(), period.getAcademicYear(), period.getSemester(),
            period.getStartsOn(), period.getEndsOn(), period.isActive(),
            period.getRegistrationOpensOn(), period.getRegistrationClosesOn());
    }

    private String facultyName(UUID institutionId, UUID departmentId, String legacyFaculty) {
        if (departmentId == null) {
            if (legacyFaculty == null || legacyFaculty.isBlank()) {
                throw new IllegalArgumentException("Select a department or provide the existing faculty name");
            }
            return legacyFaculty.trim();
        }
        AcademicUnit department = units.findByIdAndInstitutionId(departmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Department not found"));
        if (department.getType() != AcademicUnitType.DEPARTMENT || !department.isActive()) {
            throw new IllegalArgumentException("Select an active department");
        }
        AcademicUnit parent = units.findByIdAndInstitutionId(department.getParentUnitId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Department parent not found"));
        if (parent.getType() == AcademicUnitType.FACULTY || parent.getType() == AcademicUnitType.SCHOOL) {
            if (!parent.isActive()) {
                throw new IllegalArgumentException("Department must belong to an active faculty or school");
            }
            return parent.getName();
        }
        throw new IllegalArgumentException("Department must belong to an active faculty or school");
    }

    private void assertDepartmentInScope(GovernanceDtos.ScopeSummaryResponse scope, UUID departmentId) {
        if (!scope.unrestricted()
            && (departmentId == null
                || scope.accessibleUnits().stream().noneMatch(unit -> unit.id().equals(departmentId)))) {
            throw new AccessDeniedException("Your leadership appointment does not include this department");
        }
    }

    private void assertProgrammeInScope(GovernanceDtos.ScopeSummaryResponse scope, Programme programme) {
        if (scope.unrestricted() || scope.accessibleProgrammes().contains(programme.getId())) return;
        assertDepartmentInScope(scope, programme.getDepartmentId());
    }
}
