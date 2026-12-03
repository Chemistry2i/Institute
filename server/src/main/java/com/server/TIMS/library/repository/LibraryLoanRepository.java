package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryLoan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LibraryLoanRepository extends JpaRepository<LibraryLoan, UUID> {
    Optional<LibraryLoan> findByCopyIdAndInstitutionIdAndReturnedAtIsNull(UUID copyId, UUID institutionId);
    Optional<LibraryLoan> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Page<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNull(UUID institutionId, Pageable pageable);
    Page<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(UUID institutionId,
                                                                              java.time.LocalDate date,
                                                                              Pageable pageable);
    List<LibraryLoan> findAllByInstitutionIdAndStudentIdAndReturnedAtIsNull(UUID institutionId, UUID studentId);
    List<LibraryLoan> findAllByInstitutionIdAndStudentIdInAndReturnedAtIsNull(
        UUID institutionId, Collection<UUID> studentIds);
    long countByInstitutionIdAndReturnedAtIsNull(UUID institutionId);
    long countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(UUID institutionId, java.time.LocalDate date);
}
