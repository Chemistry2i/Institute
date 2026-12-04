package com.server.TIMS.audit.repository;

import com.server.TIMS.audit.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.time.Instant;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    @Modifying
    @Query("delete from AuditEvent event where event.institutionId = :institutionId and event.occurredAt < :cutoffAt")
    int deleteByInstitutionIdAndOccurredAtBefore(
        @Param("institutionId") UUID institutionId, @Param("cutoffAt") Instant cutoffAt);
    long countByInstitutionIdAndOccurredAtBefore(UUID institutionId, Instant cutoff);
    Page<AuditEvent> findAllByInstitutionIdAndActionOrderByOccurredAtDesc(
        UUID institutionId, String action, Pageable pageable);
    Page<AuditEvent> findAllByInstitutionIdAndActionInOrderByOccurredAtDesc(
        UUID institutionId, java.util.Collection<String> actions, Pageable pageable);

    @Query("""
        select event from AuditEvent event
        where event.institutionId = :institutionId
          and event.action in :actions
          and (:fromInstant is null or event.occurredAt >= :fromInstant)
          and (:toInstant is null or event.occurredAt < :toInstant)
        order by event.occurredAt desc
        """)
    Page<AuditEvent> searchSecurityEvents(
        @Param("institutionId") UUID institutionId,
        @Param("actions") java.util.Collection<String> actions,
        @Param("fromInstant") Instant fromInstant,
        @Param("toInstant") Instant toInstant,
        Pageable pageable);
    List<AuditEvent> findAllByInstitutionIdAndResourceAndResourceIdOrderByOccurredAtDesc(
        UUID institutionId, String resource, String resourceId);
    long countByInstitutionIdAndActionAndResourceAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
        UUID institutionId, String action, String resource, Instant start, Instant end);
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

    @Query("""
        select event from AuditEvent event
        where event.institutionId = :institutionId
          and (:query is null or
            lower(event.action) like lower(concat('%', :query, '%')) or
            lower(event.resource) like lower(concat('%', :query, '%')) or
            lower(event.details) like lower(concat('%', :query, '%')))
        order by event.occurredAt desc
        """)
    List<AuditEvent> findAllForExport(@Param("institutionId") UUID institutionId,
                                      @Param("query") String query,
                                      Pageable pageable);
}
