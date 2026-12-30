package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.application.OrganisationalScopeService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AcademicOverviewService {
    private final AcademicUnitRepository units;
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courseUnits;
    private final CampusRepository campuses;
    private final StudentRepository students;
    private final InstitutionRepository institutions;
    private final OrganisationalScopeService scopeService;

    public AcademicOverviewService(AcademicUnitRepository units, ProgrammeRepository programmes,
                                   CourseUnitRepository courseUnits, CampusRepository campuses,
                                   StudentRepository students, InstitutionRepository institutions,
                                   OrganisationalScopeService scopeService) {
        this.units = units;
        this.programmes = programmes;
        this.courseUnits = courseUnits;
        this.campuses = campuses;
        this.students = students;
        this.institutions = institutions;
        this.scopeService = scopeService;
    }

    @Transactional(readOnly = true)
    public AcademicDtos.InstitutionOverviewResponse currentInstitutionOverview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        var institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is unavailable"));
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        if (isRestrictedScope(scope)) {
            List<UUID> programmeIds = List.copyOf(scope.accessibleProgrammes());
            long facultyCount = scope.accessibleUnits().stream()
                .filter(unit -> AcademicUnitType.FACULTY.name().equals(unit.type())
                    || AcademicUnitType.SCHOOL.name().equals(unit.type())).count();
            long departmentCount = scope.accessibleUnits().stream()
                .filter(unit -> AcademicUnitType.DEPARTMENT.name().equals(unit.type())).count();
            return new AcademicDtos.InstitutionOverviewResponse(
                institution.getName(),
                institution.getCode(),
                programmeIds.isEmpty() ? 0 : students.countByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds),
                programmeIds.isEmpty() ? 0 : students.countDistinctCampusesByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds),
                facultyCount,
                departmentCount,
                programmeIds.size(),
                programmeIds.isEmpty() ? 0 : courseUnits.countByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds));
        }
        return new AcademicDtos.InstitutionOverviewResponse(
            institution.getName(),
            institution.getCode(),
            students.countByInstitutionId(institutionId),
            campuses.countByInstitutionId(institutionId),
            units.countByInstitutionIdAndTypeIn(
                institutionId, java.util.List.of(AcademicUnitType.FACULTY, AcademicUnitType.SCHOOL)),
            units.countByInstitutionIdAndType(institutionId, AcademicUnitType.DEPARTMENT),
            programmes.countByInstitutionId(institutionId),
            courseUnits.countByInstitutionId(institutionId));
    }

    @Transactional(readOnly = true)
    public AcademicDtos.AcademicRecordStudentCountResponse studentCount(String recordType, UUID recordId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        boolean restricted = isRestrictedScope(scope);
        String type = recordType.toUpperCase(Locale.ROOT);

        if ("CAMPUS".equals(type)) {
            campuses.findByIdAndInstitutionId(recordId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Campus not found"));
            if (!restricted) {
                return new AcademicDtos.AcademicRecordStudentCountResponse(
                    students.countByInstitutionIdAndCampusId(institutionId, recordId));
            }
            List<UUID> programmeIds = List.copyOf(scope.accessibleProgrammes());
            return new AcademicDtos.AcademicRecordStudentCountResponse(programmeIds.isEmpty() ? 0
                : students.countByInstitutionIdAndCampusIdAndProgrammeIdIn(institutionId, recordId, programmeIds));
        }

        if ("PROGRAMME".equals(type)) {
            var programme = programmes.findByIdAndInstitutionId(recordId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
            if (restricted && !scope.accessibleProgrammes().contains(programme.getId())) {
                throw new AccessDeniedException("Your leadership appointment does not include this programme");
            }
            return new AcademicDtos.AcademicRecordStudentCountResponse(
                students.countByInstitutionIdAndProgrammeId(institutionId, recordId));
        }

        if ("UNIT".equals(type) || "DEPARTMENT".equals(type)) {
            var selected = units.findByIdAndInstitutionId(recordId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Academic unit not found"));
            boolean department = selected.getType() == AcademicUnitType.DEPARTMENT;
            if ("DEPARTMENT".equals(type) != department) {
                throw new IllegalArgumentException("Academic record type does not match the selected unit");
            }
            if (restricted && !isAccessible(scope, recordId)) {
                throw new AccessDeniedException("Your leadership appointment does not include this academic unit");
            }
            List<com.server.TIMS.academic.domain.AcademicUnit> allUnits =
                units.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
            Set<UUID> descendants = new HashSet<>();
            descendants.add(recordId);
            boolean added;
            do {
                added = false;
                for (var unit : allUnits) {
                    if (unit.getParentUnitId() != null && descendants.contains(unit.getParentUnitId())
                        && descendants.add(unit.getId())) {
                        added = true;
                    }
                }
            } while (added);
            Set<UUID> departmentIds = new HashSet<>();
            for (var unit : allUnits) {
                if (unit.getType() == AcademicUnitType.DEPARTMENT && descendants.contains(unit.getId())
                    && (!restricted || isAccessible(scope, unit.getId()))) {
                    departmentIds.add(unit.getId());
                }
            }
            List<UUID> programmeIds = departmentIds.isEmpty() ? List.of()
                : programmes.findAllByInstitutionIdAndDepartmentIdIn(institutionId, departmentIds).stream()
                    .map(com.server.TIMS.academic.domain.Programme::getId)
                    .toList();
            return new AcademicDtos.AcademicRecordStudentCountResponse(programmeIds.isEmpty() ? 0
                : students.countByInstitutionIdAndProgrammeIdIn(institutionId, programmeIds));
        }

        throw new IllegalArgumentException("Unsupported academic record type");
    }

    private boolean isRestrictedScope(GovernanceDtos.ScopeSummaryResponse scope) {
        return !scope.unrestricted();
    }

    private boolean isAccessible(GovernanceDtos.ScopeSummaryResponse scope, UUID unitId) {
        return scope.accessibleUnits().stream().anyMatch(unit -> unit.id().equals(unitId));
    }
}
