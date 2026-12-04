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

import java.time.ZoneId;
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
        validateSettings(request.timezone(), request.currency(), request.locale());
        institution.update(request.name().trim(), request.timezone().trim(), request.currency().trim().toUpperCase(),
            clean(request.shortName()), clean(request.location()), clean(request.email()), clean(request.phone()),
            clean(request.address()), clean(request.locale()));
        auditService.record(null, "UPDATE", "INSTITUTION", id.toString(), "Institution settings updated");
        return toResponse(institution);
    }

    @Transactional(readOnly = true)
    public InstitutionDtos.Response current() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return institutions.findById(institutionId).map(this::toResponse)
            .orElseThrow(() -> new IllegalArgumentException("Institution not found"));
    }

    @Transactional(readOnly = true)
    public InstitutionDtos.AppearanceResponse currentAppearance() {
        Institution institution = institutions.findById(TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Institution not found"));
        return toAppearanceResponse(institution);
    }

    @Transactional
    public InstitutionDtos.AppearanceResponse updateCurrentAppearance(InstitutionDtos.AppearanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Institution not found"));
        institution.updateAppearance(request.primaryColor().toUpperCase(), request.secondaryColor().toUpperCase(),
            request.successColor().toUpperCase(), request.warningColor().toUpperCase(),
            request.dangerColor().toUpperCase(), request.infoColor().toUpperCase(),
            request.mode().toLowerCase());
        auditService.record(null, "UPDATE", "INSTITUTION_APPEARANCE", institutionId.toString(),
            "Institution appearance settings updated");
        return toAppearanceResponse(institution);
    }

    private void requireCurrentInstitution(UUID id) {
        if (!TenantContext.requireInstitutionId().equals(id)) {
            throw new IllegalArgumentException("Institution not found");
        }
    }

    private InstitutionDtos.Response toResponse(Institution institution) {
        return new InstitutionDtos.Response(institution.getId(), institution.getName(), institution.getCode(),
            institution.getTimezone(), institution.getCurrency(), institution.isActive(),
            institution.getShortName(), institution.getLocation(), institution.getEmail(),
            institution.getPhone(), institution.getAddress(), institution.getLocale());
    }

    private InstitutionDtos.AppearanceResponse toAppearanceResponse(Institution institution) {
        return new InstitutionDtos.AppearanceResponse(institution.getThemePrimaryColor(),
            institution.getThemeSecondaryColor(), institution.getThemeSuccessColor(),
            institution.getThemeWarningColor(), institution.getThemeDangerColor(),
            institution.getThemeInfoColor(), institution.getThemeMode());
    }

    @Transactional(readOnly = true)
    public List<InstitutionDtos.CampusResponse> campuses() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return campuses.findAllByInstitutionId(institutionId).stream().map(this::toCampusResponse).toList();
    }

    @Transactional
    public InstitutionDtos.CampusResponse createCampus(InstitutionDtos.CampusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.location() == null || request.location().isBlank()) {
            throw new IllegalArgumentException("Campus location is required");
        }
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
        if (request.location() == null || request.location().isBlank()) {
            throw new IllegalArgumentException("Campus location is required");
        }
        Campus campus = campuses.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Campus not found"));
        if (!campus.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Campus codes cannot be changed");
        }
        campus.update(request.name().trim(), request.location());
        if (!request.active() && campuses.findAllByInstitutionId(institutionId).stream()
            .filter(Campus::isActive).count() == 1 && campus.isActive()) {
            throw new IllegalArgumentException("At least one campus must remain active");
        }
        campus.setActive(request.active());
        auditService.record(null, "UPDATE", "CAMPUS", id.toString(), "Campus updated");
        return toCampusResponse(campus);
    }

    private InstitutionDtos.CampusResponse toCampusResponse(Campus campus) {
        return new InstitutionDtos.CampusResponse(campus.getId(), campus.getCode(), campus.getName(),
            campus.getLocation(), campus.isActive());
    }

    private void validateSettings(String timezone, String currency, String locale) {
        try {
            ZoneId.of(timezone.trim());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Timezone is not valid");
        }
        String normalizedCurrency = currency == null ? "" : currency.trim().toUpperCase();
        if (!normalizedCurrency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Currency must be a three-letter code");
        }
        if (locale != null && !locale.trim().matches("[A-Za-z]{2}(?:-[A-Za-z]{2})?")) {
            throw new IllegalArgumentException("Locale is not valid");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
