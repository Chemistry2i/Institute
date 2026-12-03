package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementSupplier;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementSupplierRepository extends JpaRepository<ProcurementSupplier, UUID> {
    List<ProcurementSupplier> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    Optional<ProcurementSupplier> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndNameIgnoreCase(UUID institutionId, String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from ProcurementSupplier row where row.id = :id and row.institutionId = :institutionId")
    Optional<ProcurementSupplier> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
