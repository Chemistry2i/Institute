package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.OperationalModule;
import com.server.TIMS.operations.domain.OperationalRecord;
import com.server.TIMS.operations.domain.OperationalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface OperationalRecordRepository extends JpaRepository<OperationalRecord, UUID>, JpaSpecificationExecutor<OperationalRecord> {
    java.util.Optional<OperationalRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Query("""
        select operationalRecord from OperationalRecord operationalRecord
        where operationalRecord.institutionId = :institutionId
          and operationalRecord.module = :module
          and (lower(operationalRecord.reference) like lower(concat('%', :query, '%'))
            or lower(operationalRecord.title) like lower(concat('%', :query, '%'))
            or lower(operationalRecord.subject) like lower(concat('%', :query, '%')))
        """)
    Page<OperationalRecord> search(@Param("institutionId") UUID institutionId,
                                   @Param("module") OperationalModule module,
                                   @Param("query") String query, Pageable pageable);
    boolean existsByInstitutionIdAndModuleAndReferenceIgnoreCase(UUID institutionId, OperationalModule module, String reference);
    long countByInstitutionIdAndModule(UUID institutionId, OperationalModule module);
    long countByInstitutionIdAndModuleAndStatus(UUID institutionId, OperationalModule module, OperationalStatus status);
}
