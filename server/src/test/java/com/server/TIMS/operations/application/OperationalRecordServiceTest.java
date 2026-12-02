package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.operations.api.OperationalDtos;
import com.server.TIMS.operations.domain.OperationalModule;
import com.server.TIMS.operations.repository.OperationalRecordRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OperationalRecordServiceTest {
    @Test
    void rejectsDuplicateModuleReference() {
        OperationalRecordRepository records = mock(OperationalRecordRepository.class);
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        when(records.existsByInstitutionIdAndModuleAndReferenceIgnoreCase(institutionId, OperationalModule.ADMISSIONS, "APP-1")).thenReturn(true);
        OperationalRecordService service = new OperationalRecordService(records, mock(AuditService.class));
        var request = new OperationalDtos.CreateRequest("APP-1", "Application", "Applicant", "August intake", com.server.TIMS.operations.domain.OperationalStatus.UNDER_REVIEW, null);

        try {
            assertThatThrownBy(() -> service.create(OperationalModule.ADMISSIONS, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Reference is already in use for this module");
        } finally {
            TenantContext.clear();
        }
    }
}
