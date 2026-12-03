package com.server.TIMS.graduation.repository;

import com.server.TIMS.graduation.domain.GraduationCeremony;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraduationCeremonyRepository extends JpaRepository<GraduationCeremony, UUID> {
    List<GraduationCeremony> findAllByInstitutionIdOrderByCeremonyDateDesc(UUID institutionId);
    Optional<GraduationCeremony> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ceremony from GraduationCeremony ceremony where ceremony.id = :id and ceremony.institutionId = :institutionId")
    Optional<GraduationCeremony> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
