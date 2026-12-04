package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryAutomationEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.UUID;

public interface LibraryAutomationEventRepository extends JpaRepository<LibraryAutomationEvent, UUID> {
    boolean existsByInstitutionIdAndLoanIdAndEventTypeAndDueOn(
        UUID institutionId, UUID loanId, String eventType, LocalDate dueOn);
}
