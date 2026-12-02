package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AcademicUnitService {
    private final AcademicUnitRepository units;
    private final ProgrammeRepository programmes;
    private final AuditService auditService;

    public AcademicUnitService(AcademicUnitRepository units, ProgrammeRepository programmes, AuditService auditService) {
        this.units = units;
        this.programmes = programmes;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.AcademicUnitResponse> list(AcademicUnitType type) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AcademicUnit> allUnits = units.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
        Map<UUID, String> namesById = allUnits.stream()
            .collect(Collectors.toMap(AcademicUnit::getId, AcademicUnit::getName));
        return allUnits.stream()
            .filter(unit -> type == null || unit.getType() == type)
            .map(unit -> toResponse(unit, namesById.get(unit.getParentUnitId())))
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
        AcademicUnit unit = new AcademicUnit(request.type(), code, request.name().trim(), request.parentUnitId());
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
        validateParent(institutionId, unit.getType(), request.parentUnitId(), id);
        unit.update(request.name().trim(), request.parentUnitId());
        auditService.record(null, "UPDATE", "ACADEMIC_UNIT", id.toString(), "Academic unit updated");
        return toResponse(unit);
    }

    @Transactional
    public AcademicDtos.AcademicUnitResponse changeStatus(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AcademicUnit unit = units.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic unit not found"));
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
        if (parentId == null || parentId.equals(unitId)) {
            throw new IllegalArgumentException("A school or department must have a valid parent unit");
        }
        AcademicUnit parent = findUnit(institutionId, parentId);
        if (!parent.isActive()) throw new IllegalArgumentException("Parent academic unit is inactive");
        boolean validParent = type == AcademicUnitType.SCHOOL
            ? parent.getType() == AcademicUnitType.FACULTY
            : parent.getType() == AcademicUnitType.FACULTY || parent.getType() == AcademicUnitType.SCHOOL;
        if (!validParent) throw new IllegalArgumentException("The selected parent is not valid for this academic unit type");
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
        return new AcademicDtos.AcademicUnitResponse(unit.getId(), unit.getType(), unit.getCode(),
            unit.getName(), unit.getParentUnitId(), parentName, unit.isActive());
    }
}
