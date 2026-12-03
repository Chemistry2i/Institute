package com.server.TIMS.accommodation.repository;

import com.server.TIMS.accommodation.domain.Residence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResidenceRepository extends JpaRepository<Residence, UUID> {
    List<Residence> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Residence> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select residence from Residence residence where residence.id = :id and residence.institutionId = :institutionId")
    Optional<Residence> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
