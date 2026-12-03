package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.InternshipHost;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InternshipHostRepository extends JpaRepository<InternshipHost, UUID> {
    List<InternshipHost> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<InternshipHost> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select host from InternshipHost host where host.id = :id and host.institutionId = :institutionId")
    Optional<InternshipHost> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
