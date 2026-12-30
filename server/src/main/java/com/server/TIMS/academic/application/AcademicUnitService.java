package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.application.OrganisationalScopeService;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.time.LocalDate;
import java.util.stream.Collectors;

@Service
public class AcademicUnitService {
    private final AcademicUnitRepository units;
    private final ProgrammeRepository programmes;
    private final AuditService auditService;
    private final StaffLeadershipAppointmentRepository leadershipAppointments;
    private final UserAccountRepository userAccounts;
    private final OrganisationalScopeService scopeService;

    public AcademicUnitService(AcademicUnitRepository units, ProgrammeRepository programmes, AuditService auditService,
                              StaffLeadershipAppointmentRepository leadershipAppointments,
                              UserAccountRepository userAccounts, OrganisationalScopeService scopeService) {
        this.units = units;
        this.programmes = programmes;
        this.auditService = auditService;
        this.leadershipAppointments = leadershipAppointments;
        this.userAccounts = userAccounts;
        this.scopeService = scopeService;
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.AcademicUnitResponse> list(AcademicUnitType type) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        java.util.Set<UUID> accessibleIds = scope.accessibleUnits().stream()
            .map(GovernanceDtos.UnitOption::id).collect(Collectors.toSet());
        List<AcademicUnit> allUnits = units.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
        Map<UUID, String> namesById = allUnits.stream()
            .collect(Collectors.toMap(AcademicUnit::getId, AcademicUnit::getName));
        LocalDate today = LocalDate.now();
        Map<UUID, StaffLeadershipAppointment> deanAppointments = new LinkedHashMap<>();
        Map<UUID, StaffLeadershipAppointment> hodAppointments = new LinkedHashMap<>();
        if (!allUnits.isEmpty()) {
            leadershipAppointments.findAllByInstitutionIdAndAcademicUnitIdInOrderByStartsOnDesc(
                    institutionId, allUnits.stream().map(AcademicUnit::getId).toList())
                .stream()
                .filter(appointment -> appointment.isActiveOn(today))
                .forEach(appointment -> {
                    if (appointment.getPosition() == StaffLeadershipPosition.DEAN_OF_FACULTY) {
                        deanAppointments.putIfAbsent(appointment.getAcademicUnitId(), appointment);
                    } else if (appointment.getPosition() == StaffLeadershipPosition.HEAD_OF_DEPARTMENT) {
                        hodAppointments.putIfAbsent(appointment.getAcademicUnitId(), appointment);
                    }
                });
        }
        List<UUID> leaderIds = java.util.stream.Stream.concat(
                deanAppointments.values().stream(), hodAppointments.values().stream())
            .map(StaffLeadershipAppointment::getAccountId).distinct().toList();
        Map<UUID, String> leaderNames = userAccounts.findAllByInstitutionIdAndIdIn(institutionId, leaderIds).stream()
            .collect(Collectors.toMap(account -> account.getId(),
                account -> account.getFirstName() + " " + account.getLastName()));
        return allUnits.stream()
            .filter(unit -> scope.unrestricted() || accessibleIds.contains(unit.getId()))
            .filter(unit -> type == null || unit.getType() == type)
            .map(unit -> toResponse(unit, namesById.get(unit.getParentUnitId()),
                leaderName(deanAppointments, leaderNames, unit.getId()),
                leaderName(hodAppointments, leaderNames, unit.getId())))
            .toList();
    }

    @Transactional
    public AcademicDtos.AcademicUnitResponse create(AcademicDtos.AcademicUnitRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String code = request.code().trim();
        if (units.existsByInstitutionIdAndTypeAndCodeIgnoreCase(institutionId, request.type(), code)) {
            throw new IllegalArgumentException("Academic unit code is already in use for this unit type");
        }
        validateParent(institutionId, request.type(), request.parentUnitId(), null);
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        if (!scope.unrestricted()) {
            boolean deanOwnsParent = request.type() == AcademicUnitType.DEPARTMENT
                && request.parentUnitId() != null
                && scope.deanUnits().stream().anyMatch(unit -> unit.id().equals(request.parentUnitId()));
            if (!deanOwnsParent) {
                throw new AccessDeniedException("Only a Dean may create a department directly under an assigned faculty or school");
            }
        }
        AcademicUnit unit = new AcademicUnit(request.type(), code, request.name().trim(), request.parentUnitId());
        unit.assignCampus(request.campusId());
        unit.assignInstitutionId(institutionId);
        units.save(unit);
        auditService.record(null, "CREATE", "ACADEMIC_UNIT", unit.getId().toString(),
            request.type() + " " + code + " created");
        return toResponse(unit);
    }

    @Transactional
    public AcademicDtos.AcademicUnitResponse update(UUID id, AcademicDtos.AcademicUnitUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AcademicUnit unit = units.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic unit not found"));
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        if (!scope.unrestricted()) {
            assertUnitInScope(scope, id);
            if (request.parentUnitId() == null && unit.getParentUnitId() != null) {
                throw new AccessDeniedException("A scoped leader cannot detach an academic unit from its parent");
            }
            if (request.parentUnitId() != null && !request.parentUnitId().equals(unit.getParentUnitId())) {
                assertUnitInScope(scope, request.parentUnitId());
            }
        }
        validateParent(institutionId, unit.getType(), request.parentUnitId(), id);
        unit.update(request.name().trim(), request.parentUnitId());
        unit.assignCampus(request.campusId());
        auditService.record(null, "UPDATE", "ACADEMIC_UNIT", id.toString(), "Academic unit updated");
        return toResponse(unit);
    }

    @Transactional
    public AcademicDtos.AcademicUnitResponse changeStatus(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AcademicUnit unit = units.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic unit not found"));
        assertUnitInScope(scopeService.currentScope(), id);
        if (unit.isActive() == active) return toResponse(unit);
        if (active && unit.getParentUnitId() != null) {
            AcademicUnit parent = findUnit(institutionId, unit.getParentUnitId());
            if (!parent.isActive()) throw new IllegalArgumentException("Activate the parent academic unit first");
        }
        if (!active && units.existsByInstitutionIdAndParentUnitIdAndActiveTrue(institutionId, id)) {
            throw new IllegalArgumentException("Deactivate child academic units first");
        }
        if (!active && unit.getType() == AcademicUnitType.DEPARTMENT
            && programmes.existsByInstitutionIdAndDepartmentIdAndActiveTrue(institutionId, id)) {
            throw new IllegalArgumentException("Reassign or deactivate programmes before deactivating this department");
        }
        unit.changeActive(active);
        auditService.record(null, "STATUS_CHANGE", "ACADEMIC_UNIT", id.toString(),
            "Academic unit active state changed to " + active);
        return toResponse(unit);
    }

    private void validateParent(UUID institutionId, AcademicUnitType type, UUID parentId, UUID unitId) {
        if (type == AcademicUnitType.FACULTY) {
            if (parentId != null) throw new IllegalArgumentException("A faculty cannot have a parent academic unit");
            return;
        }

        if (type == AcademicUnitType.DEPARTMENT && parentId == null) return;
        if (parentId == null || parentId.equals(unitId)) {
            throw new IllegalArgumentException("A school must have a valid parent unit");
        }
        AcademicUnit parent = findUnit(institutionId, parentId);
        if (!parent.isActive()) throw new IllegalArgumentException("Parent academic unit is inactive");
        boolean validParent = type == AcademicUnitType.SCHOOL
            ? parent.getType() == AcademicUnitType.FACULTY
            : parent.getType() == AcademicUnitType.FACULTY || parent.getType() == AcademicUnitType.SCHOOL;
        if (!validParent) throw new IllegalArgumentException("The selected parent is not valid for this academic unit type");
    }

    private void assertUnitInScope(GovernanceDtos.ScopeSummaryResponse scope, UUID unitId) {
        if (!scope.unrestricted()
            && scope.accessibleUnits().stream().noneMatch(unit -> unit.id().equals(unitId))) {
            throw new AccessDeniedException("Your leadership appointment does not include this academic unit");
        }
    }

    private AcademicUnit findUnit(UUID institutionId, UUID id) {
        return units.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Parent academic unit not found"));
    }

    private AcademicDtos.AcademicUnitResponse toResponse(AcademicUnit unit) {
        String parentName = unit.getParentUnitId() == null ? null
            : units.findByIdAndInstitutionId(unit.getParentUnitId(), TenantContext.requireInstitutionId())
                .map(AcademicUnit::getName).orElse(null);
        return toResponse(unit, parentName);
    }

    private AcademicDtos.AcademicUnitResponse toResponse(AcademicUnit unit, String parentName) {
        return toResponse(unit, parentName, null, null);
    }

    private AcademicDtos.AcademicUnitResponse toResponse(AcademicUnit unit, String parentName,
                                                          String deanName, String hodName) {
        return new AcademicDtos.AcademicUnitResponse(unit.getId(), unit.getType(), unit.getCode(),
            unit.getName(), unit.getParentUnitId(), parentName, deanName, hodName, unit.isActive(), unit.getCampusId());
    }

    private String leaderName(Map<UUID, StaffLeadershipAppointment> appointments,
                              Map<UUID, String> leaderNames, UUID unitId) {
        StaffLeadershipAppointment appointment = appointments.get(unitId);
        return appointment == null ? null : leaderNames.get(appointment.getAccountId());
    }
}
