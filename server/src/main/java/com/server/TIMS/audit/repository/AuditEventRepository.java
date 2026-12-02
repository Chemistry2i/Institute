package com.server.TIMS.audit.repository;

import com.server.TIMS.audit.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    @Query("""
        select event from AuditEvent event
        where event.institutionId = :institutionId
          and (:query is null or
            lower(event.action) like lower(concat('%', :query, '%')) or
            lower(event.resource) like lower(concat('%', :query, '%')) or
            lower(event.details) like lower(concat('%', :query, '%')))
        """)
    Page<AuditEvent> search(@Param("institutionId") UUID institutionId,
                            @Param("query") String query, Pageable pageable);
}
