package com.server.TIMS.academic.repository;

import com.server.TIMS.academic.domain.Programme;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Programme> findByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
    Optional<Programme> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select programme from Programme programme where programme.id = :id and programme.institutionId = :institutionId")
    Optional<Programme> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    List<Programme> findAllByInstitutionId(UUID institutionId);
    List<Programme> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    List<Programme> findAllByInstitutionIdAndDepartmentIdIn(
        UUID institutionId, java.util.Collection<UUID> departmentIds);
    long countByInstitutionId(UUID institutionId);
    List<Programme> findAllByInstitutionIdOrderByCodeAsc(UUID institutionId);
    @org.springframework.data.jpa.repository.Query("""
        select programme.id from Programme programme
        where programme.institutionId = :institutionId
          and programme.departmentId in :departmentIds
        """)
    List<UUID> findIdsByInstitutionIdAndDepartmentIdIn(
        @org.springframework.data.repository.query.Param("institutionId") UUID institutionId,
        @org.springframework.data.repository.query.Param("departmentIds") java.util.Collection<UUID> departmentIds);
    boolean existsByInstitutionIdAndDepartmentIdAndActiveTrue(UUID institutionId, UUID departmentId);
}
