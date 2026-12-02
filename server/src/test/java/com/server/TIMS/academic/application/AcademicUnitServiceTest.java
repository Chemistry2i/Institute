package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class AcademicUnitServiceTest {
    private final AcademicUnitService service = new AcademicUnitService(
        mock(AcademicUnitRepository.class), mock(ProgrammeRepository.class), mock(AuditService.class));

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void departmentMustHaveAParentUnit() {
        TenantContext.setInstitutionId(UUID.randomUUID());
        var request = new AcademicDtos.AcademicUnitRequest(
            AcademicUnitType.DEPARTMENT, "SCI", "Sciences", null);

        assertThatThrownBy(() -> service.create(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A school or department must have a valid parent unit");
    }

    @Test
    void facultyCannotHaveAParentUnit() {
        TenantContext.setInstitutionId(UUID.randomUUID());
        var request = new AcademicDtos.AcademicUnitRequest(
            AcademicUnitType.FACULTY, "SCI", "Sciences", UUID.randomUUID());

        assertThatThrownBy(() -> service.create(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A faculty cannot have a parent academic unit");
    }
}
