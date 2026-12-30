package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.application.OrganisationalScopeService;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.Optional;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AcademicUnitServiceTest {
    private final AcademicUnitRepository units = mock(AcademicUnitRepository.class);
    private final AcademicUnitService service = new AcademicUnitService(
        units, mock(ProgrammeRepository.class), mock(AuditService.class),
        mock(StaffLeadershipAppointmentRepository.class), mock(UserAccountRepository.class),
        unrestrictedScopeService());

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void schoolMustHaveAParentUnit() {
        TenantContext.setInstitutionId(UUID.randomUUID());
        var request = new AcademicDtos.AcademicUnitRequest(
            AcademicUnitType.SCHOOL, "SCI", "Sciences", null);

        assertThatThrownBy(() -> service.create(request))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A school must have a valid parent unit");
    }

    @Test
    void departmentMayBeUpdatedWithoutAParentUnit() {
        UUID institutionId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        AcademicUnit department = mock(AcademicUnit.class);
        when(department.getId()).thenReturn(departmentId);
        when(department.getType()).thenReturn(AcademicUnitType.DEPARTMENT);
        when(department.getName()).thenReturn("Administration");
        when(department.getParentUnitId()).thenReturn(null);
        when(units.findByIdAndInstitutionId(departmentId, institutionId)).thenReturn(Optional.of(department));

        var response = service.update(departmentId,
            new AcademicDtos.AcademicUnitUpdateRequest("Administration", null));

        verify(department).update("Administration", null);
        assertThat(response.parentUnitId()).isNull();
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

    @Test
    void listIncludesCurrentDeanAndHeadOfDepartmentNames() {
        UUID institutionId = UUID.randomUUID();
        UUID facultyId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID deanId = UUID.randomUUID();
        UUID hodId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        AcademicUnit faculty = mock(AcademicUnit.class);
        when(faculty.getId()).thenReturn(facultyId);
        when(faculty.getType()).thenReturn(AcademicUnitType.FACULTY);
        when(faculty.getCode()).thenReturn("SCI");
        when(faculty.getName()).thenReturn("Science");
        when(faculty.isActive()).thenReturn(true);
        AcademicUnit department = mock(AcademicUnit.class);
        when(department.getId()).thenReturn(departmentId);
        when(department.getType()).thenReturn(AcademicUnitType.DEPARTMENT);
        when(department.getCode()).thenReturn("BIO");
        when(department.getName()).thenReturn("Biology");
        when(department.getParentUnitId()).thenReturn(facultyId);
        when(department.isActive()).thenReturn(true);

        StaffLeadershipAppointment deanAppointment = mock(StaffLeadershipAppointment.class);
        when(deanAppointment.getAccountId()).thenReturn(deanId);
        when(deanAppointment.getAcademicUnitId()).thenReturn(facultyId);
        when(deanAppointment.getPosition()).thenReturn(StaffLeadershipPosition.DEAN_OF_FACULTY);
        when(deanAppointment.isActiveOn(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        StaffLeadershipAppointment hodAppointment = mock(StaffLeadershipAppointment.class);
        when(hodAppointment.getAccountId()).thenReturn(hodId);
        when(hodAppointment.getAcademicUnitId()).thenReturn(departmentId);
        when(hodAppointment.getPosition()).thenReturn(StaffLeadershipPosition.HEAD_OF_DEPARTMENT);
        when(hodAppointment.isActiveOn(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        UserAccount dean = mock(UserAccount.class);
        when(dean.getId()).thenReturn(deanId);
        when(dean.getFirstName()).thenReturn("Ada");
        when(dean.getLastName()).thenReturn("Dean");
        UserAccount hod = mock(UserAccount.class);
        when(hod.getId()).thenReturn(hodId);
        when(hod.getFirstName()).thenReturn("Sam");
        when(hod.getLastName()).thenReturn("Head");

        AcademicUnitRepository unitRepository = mock(AcademicUnitRepository.class);
        StaffLeadershipAppointmentRepository appointmentRepository = mock(StaffLeadershipAppointmentRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);
        when(unitRepository.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId))
            .thenReturn(java.util.List.of(faculty, department));
        when(appointmentRepository.findAllByInstitutionIdAndAcademicUnitIdInOrderByStartsOnDesc(
            eq(institutionId), anyCollection())).thenReturn(java.util.List.of(deanAppointment, hodAppointment));
        when(userRepository.findAllByInstitutionIdAndIdIn(eq(institutionId), anyCollection()))
            .thenReturn(java.util.List.of(dean, hod));

        AcademicUnitService listService = new AcademicUnitService(unitRepository, mock(ProgrammeRepository.class),
            mock(AuditService.class), appointmentRepository, userRepository, unrestrictedScopeService());

        var units = listService.list(null);

        assertThat(units).extracting(AcademicDtos.AcademicUnitResponse::deanName)
            .containsExactly("Ada Dean", null);
        assertThat(units).extracting(AcademicDtos.AcademicUnitResponse::hodName)
            .containsExactly(null, "Sam Head");
    }

    private static OrganisationalScopeService unrestrictedScopeService() {
        OrganisationalScopeService scope = mock(OrganisationalScopeService.class);
        when(scope.currentScope()).thenReturn(new GovernanceDtos.ScopeSummaryResponse(
            null, true, List.of(), Set.of(), List.of(), List.of(), Set.of()));
        return scope;
    }

}
