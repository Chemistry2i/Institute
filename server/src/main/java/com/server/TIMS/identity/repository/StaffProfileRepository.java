package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.UUID;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, UUID> {
    Optional<StaffProfile> findByAccountIdAndInstitutionId(UUID accountId, UUID institutionId);
    Optional<StaffProfile> findByEmployeeNumberIgnoreCaseAndInstitutionId(String employeeNumber, UUID institutionId);
    Page<StaffProfile> findAllByInstitutionId(UUID institutionId, Pageable pageable);
    java.util.List<StaffProfile> findAllByInstitutionIdOrderByEmployeeNumberAsc(UUID institutionId);
    java.util.List<StaffProfile> findAllByInstitutionIdAndEmploymentStatusOrderByEmployeeNumberAsc(
        UUID institutionId, StaffEmploymentStatus employmentStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select profile from StaffProfile profile where profile.accountId = :accountId and profile.institutionId = :institutionId")
    Optional<StaffProfile> findByAccountIdAndInstitutionIdForUpdate(
        @Param("accountId") UUID accountId, @Param("institutionId") UUID institutionId);
}
