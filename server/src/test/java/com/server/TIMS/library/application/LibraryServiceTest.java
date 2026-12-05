package com.server.TIMS.library.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.library.api.LibraryDtos;
import com.server.TIMS.library.domain.LibraryCopy;
import com.server.TIMS.library.domain.LibraryCopyStatus;
import com.server.TIMS.library.repository.LibraryCatalogueRepository;
import com.server.TIMS.library.repository.LibraryClearanceRepository;
import com.server.TIMS.library.repository.LibraryCopyRepository;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.library.repository.LibraryReservationRepository;
import com.server.TIMS.library.repository.LibraryPolicyRepository;
import com.server.TIMS.library.repository.LibraryFineChargeRepository;
import com.server.TIMS.library.repository.LibraryAutomationEventRepository;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LibraryServiceTest {
    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void checkoutRejectsCopiesThatAreNotAvailable() {
        UUID institutionId = UUID.randomUUID();
        UUID programmeId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        StudentRepository students = mock(StudentRepository.class);
        LibraryCopyRepository copies = mock(LibraryCopyRepository.class);
        LibraryLoanRepository loans = mock(LibraryLoanRepository.class);
        var institutions = mock(com.server.TIMS.institution.repository.InstitutionRepository.class);
        when(institutions.findById(institutionId))
            .thenReturn(Optional.of(new Institution("Test Institution", "TEST", "UTC", "UGX")));
        LibraryService service = new LibraryService(mock(LibraryCatalogueRepository.class), copies, loans,
            mock(LibraryClearanceRepository.class), students, mock(LibraryReservationRepository.class),
            mock(LibraryPolicyRepository.class), mock(LibraryFineChargeRepository.class),
            mock(LibraryAutomationEventRepository.class), institutions,
            mock(FinanceService.class), mock(NotificationService.class), mock(AuditService.class));
        Student student = new Student("STU-1", "Alex", "Student", "alex@example.test", programmeId, 2025);
        LibraryCopy copy = new LibraryCopy(UUID.randomUUID(), "BC-1", "A1");
        copy.changeStatus(LibraryCopyStatus.ON_LOAN);
        when(students.findByStudentNumberIgnoreCaseAndInstitutionId("STU-1", institutionId))
            .thenReturn(Optional.of(student));
        when(copies.lockByBarcodeAndInstitutionId("BC-1", institutionId)).thenReturn(Optional.of(copy));

        assertThatThrownBy(() -> service.checkout(new LibraryDtos.CheckoutRequest("BC-1", "STU-1")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("This copy is not available for checkout");
        verify(loans, never()).save(any());
    }
}
