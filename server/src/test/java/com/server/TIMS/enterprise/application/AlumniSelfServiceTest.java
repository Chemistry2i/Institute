package com.server.TIMS.enterprise.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.repository.DocumentTemplateRepository;
import com.server.TIMS.documents.repository.OfficialDocumentRequestRepository;
import com.server.TIMS.enterprise.domain.AlumniProfile;
import com.server.TIMS.enterprise.repository.AlumniCareerOutcomeRepository;
import com.server.TIMS.enterprise.repository.AlumniDonationRepository;
import com.server.TIMS.enterprise.repository.AlumniProfileRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlumniSelfServiceTest {
    private final UUID institutionId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();
    private final AlumniProfileRepository alumniProfiles = mock(AlumniProfileRepository.class);
    private final StudentRepository students = mock(StudentRepository.class);
    private final AlumniSelfService service = new AlumniSelfService(
        alumniProfiles,
        mock(AlumniDonationRepository.class),
        mock(AlumniCareerOutcomeRepository.class),
        mock(OfficialDocumentRequestRepository.class),
        mock(DocumentTemplateRepository.class),
        students,
        mock(AuditService.class));

    @BeforeEach
    void authenticateAsLinkedStudent() {
        TenantContext.setInstitutionId(institutionId);
        var user = new TenantUserDetails(accountId, institutionId, "student@example.edu", "",
            true, List.of());
        org.springframework.security.core.context.SecurityContextHolder.getContext()
            .setAuthentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        when(students.findByInstitutionIdAndAccountId(institutionId, accountId))
            .thenReturn(Optional.of(student));

        AlumniProfile profile = new AlumniProfile(studentId, 2026, "Chemistry", null, null, null,
            "student@example.edu", null, false);
        profile.assignInstitutionId(institutionId);
        when(alumniProfiles.findByInstitutionIdAndStudentId(institutionId, studentId))
            .thenReturn(Optional.of(profile));
    }

    @AfterEach
    void clearContext() {
        TenantContext.clear();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void changingContactEmailDoesNotBreakTheAlumniAccountLink() {
        var request = new AlumniSelfService.AlumniSelfUpdateRequest(
            "Example University", "Researcher", "new-address@example.edu", "+256700000000", true);

        assertThat(service.updateMyProfile(request).email()).isEqualTo("new-address@example.edu");
        assertThat(service.myProfileResponse().email()).isEqualTo("new-address@example.edu");
        verify(alumniProfiles, times(2))
            .findByInstitutionIdAndStudentId(institutionId, studentId);
    }
}
