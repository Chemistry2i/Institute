package com.server.TIMS.library.repository;

import com.server.TIMS.library.domain.LibraryLoan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LibraryLoanRepository extends JpaRepository<LibraryLoan, UUID> {
    Optional<LibraryLoan> findByCopyIdAndInstitutionIdAndReturnedAtIsNull(UUID copyId, UUID institutionId);
    Optional<LibraryLoan> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select loan from LibraryLoan loan where loan.id = :id and loan.institutionId = :institutionId")
    Optional<LibraryLoan> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    Page<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNull(UUID institutionId, Pageable pageable);
    List<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNull(UUID institutionId);
    Page<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(UUID institutionId,
                                                                              java.time.LocalDate date,
                                                                              Pageable pageable);
    List<LibraryLoan> findAllByInstitutionIdAndStudentIdAndReturnedAtIsNull(UUID institutionId, UUID studentId);
    List<LibraryLoan> findAllByInstitutionIdAndStudentIdInAndReturnedAtIsNull(
        UUID institutionId, Collection<UUID> studentIds);
    List<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(
        UUID institutionId, java.time.LocalDate date);
    List<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNullAndDueOn(
        UUID institutionId, java.time.LocalDate date);
    List<LibraryLoan> findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBetween(
        UUID institutionId, java.time.LocalDate from, java.time.LocalDate to);
    long countByInstitutionIdAndReturnedAtIsNull(UUID institutionId);
    long countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(UUID institutionId, java.time.LocalDate date);
}
