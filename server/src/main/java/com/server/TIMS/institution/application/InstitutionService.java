package com.server.TIMS.institution.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.institution.api.InstitutionDtos;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.domain.Campus;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.List;

@Service
public class InstitutionService {
    private final InstitutionRepository institutions;
    private final CampusRepository campuses;
    private final AuditService auditService;

    public InstitutionService(InstitutionRepository institutions, CampusRepository campuses, AuditService auditService) {
        this.institutions = institutions;
        this.campuses = campuses;
        this.auditService = auditService;
    }

    @Transactional
    public InstitutionDtos.Response create(InstitutionDtos.CreateRequest request) {
        if (institutions.existsByCodeIgnoreCase(request.code())) {
            throw new IllegalArgumentException("Institution code is already in use");
        }
        Institution institution = institutions.save(new Institution(request.name(), request.code(), request.timezone(), request.currency()));
        auditService.recordForInstitution(institution.getId(), null, "CREATE", "INSTITUTION",
            institution.getId().toString(), "Institution created");
        return toResponse(institution);
    }

    @Transactional(readOnly = true)
    public InstitutionDtos.Response get(UUID id) {
        requireCurrentInstitution(id);
        return institutions.findById(id).map(this::toResponse)
            .orElseThrow(() -> new IllegalArgumentException("Institution not found"));
    }

    @Transactional
    public InstitutionDtos.Response update(UUID id, InstitutionDtos.UpdateRequest request) {
        requireCurrentInstitution(id);
        Institution institution = institutions.findById(id).orElseThrow(() -> new IllegalArgumentException("Institution not found"));
        institution.update(request.name(), request.timezone(), request.currency());
        return toResponse(institution);
    }

    private void requireCurrentInstitution(UUID id) {
        if (!TenantContext.requireInstitutionId().equals(id)) {
            throw new IllegalArgumentException("Institution not found");
        }
    }

    private InstitutionDtos.Response toResponse(Institution institution) {
        return new InstitutionDtos.Response(institution.getId(), institution.getName(), institution.getCode(), institution.getTimezone(), institution.getCurrency(), institution.isActive());
    }

    @Transactional(readOnly = true)
    public List<InstitutionDtos.CampusResponse> campuses() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return campuses.findAllByInstitutionId(institutionId).stream().map(this::toCampusResponse).toList();
    }

    @Transactional
    public InstitutionDtos.CampusResponse createCampus(InstitutionDtos.CampusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (campuses.existsByInstitutionIdAndCodeIgnoreCase(institutionId, request.code().trim())) {
            throw new IllegalArgumentException("Campus code is already in use");
        }
        Campus campus = new Campus(request.code().trim(), request.name().trim(), request.location());
        campus.assignInstitutionId(institutionId);
        campus.setActive(request.active());
        campuses.save(campus);
        auditService.record(null, "CREATE", "CAMPUS", campus.getId().toString(), "Campus created");
        return toCampusResponse(campus);
    }

    @Transactional
    public InstitutionDtos.CampusResponse updateCampus(UUID id, InstitutionDtos.CampusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Campus campus = campuses.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Campus not found"));
        if (!campus.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Campus codes cannot be changed");
        }
        campus.update(request.name().trim(), request.location());
        campus.setActive(request.active());
        auditService.record(null, "UPDATE", "CAMPUS", id.toString(), "Campus updated");
        return toCampusResponse(campus);
    }

    private InstitutionDtos.CampusResponse toCampusResponse(Campus campus) {
        return new InstitutionDtos.CampusResponse(campus.getId(), campus.getCode(), campus.getName(),
            campus.getLocation(), campus.isActive());
    }
}
