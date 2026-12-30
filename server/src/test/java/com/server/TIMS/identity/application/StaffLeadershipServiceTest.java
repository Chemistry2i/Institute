package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffLeadershipDtos;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StaffLeadershipServiceTest {
    private final UUID institutionId = UUID.randomUUID();
    private final UUID staffId = UUID.randomUUID();

    @AfterEach
    void clearRequestContext() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void deanAppointmentCannotBeAssignedToDepartment() {
        TenantContext.setInstitutionId(institutionId);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(new TenantUserDetails(UUID.randomUUID(), institutionId,
                "admin@example.com", "hash", true, List.of()), "hash", List.of()));
        StaffProfileRepository profiles = mock(StaffProfileRepository.class);
        AcademicUnitRepository academicUnits = mock(AcademicUnitRepository.class);
        StaffLeadershipAppointmentRepository appointments = mock(StaffLeadershipAppointmentRepository.class);
        StaffProfile profile = new StaffProfile(staffId, "EMP-101", "Lecturer", "Computing",
            "FULL_TIME", LocalDate.now().minusYears(1), null);
        UUID departmentId = UUID.randomUUID();
        AcademicUnit department = new AcademicUnit(AcademicUnitType.DEPARTMENT, "COMP", "Computing", null);
        department.assignInstitutionId(institutionId);
        when(profiles.findByAccountIdAndInstitutionId(staffId, institutionId)).thenReturn(Optional.of(profile));
        when(academicUnits.findByIdAndInstitutionId(departmentId, institutionId)).thenReturn(Optional.of(department));
        StaffLeadershipService service = new StaffLeadershipService(appointments, profiles, academicUnits,
            mock(ProgrammeRepository.class),
            mock(CampusRepository.class), mock(UserAccountRepository.class), mock(AuditService.class));

        assertThatThrownBy(() -> service.appoint(staffId, new StaffLeadershipDtos.CreateRequest(
            StaffLeadershipPosition.DEAN_OF_FACULTY, departmentId, null, null, LocalDate.now(), false,
            "Appointment approved", null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A Dean of Faculty appointment must be scoped to a faculty or school");
        verify(appointments, never()).save(any());
    }
}
