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
        """)
    Page<AuditEvent> searchSecurityEvents(
        @Param("institutionId") UUID institutionId,
        @Param("actions") java.util.Collection<String> actions,
        @Param("fromInstant") Instant fromInstant,
        @Param("toInstant") Instant toInstant,
        Pageable pageable);

    @Query("""
        select event from AuditEvent event
        left join UserAccount actor on actor.id = event.actorUserId
          and actor.institutionId = :institutionId
        where event.institutionId = :institutionId
          and event.action in :actions
          and (:fromInstant is null or event.occurredAt >= :fromInstant)
          and (:toInstant is null or event.occurredAt < :toInstant)
          and (
            lower(concat(coalesce(actor.firstName, ''), concat(' ', coalesce(actor.lastName, ''))))
              like lower(concat('%', :accountQuery, '%'))
            or lower(coalesce(actor.email, '')) like lower(concat('%', :accountQuery, '%'))
            or lower(coalesce(event.resourceId, '')) like lower(concat('%', :accountQuery, '%'))
            or lower(coalesce(event.details, '')) like lower(concat('%', :accountQuery, '%'))
          )
        """)
    Page<AuditEvent> searchSecurityEventsByAccountQuery(
        @Param("institutionId") UUID institutionId,
        @Param("actions") java.util.Collection<String> actions,
        @Param("fromInstant") Instant fromInstant,
        @Param("toInstant") Instant toInstant,
        @Param("accountQuery") String accountQuery,
        Pageable pageable);

    List<AuditEvent> findAllByInstitutionIdAndResourceAndResourceIdOrderByOccurredAtDesc(
        UUID institutionId, String resource, String resourceId);
    long countByInstitutionIdAndActionAndResourceAndOccurredAtGreaterThanEqualAndOccurredAtLessThan(
        UUID institutionId, String action, String resource, Instant start, Instant end);
    @Query("""
        select event from AuditEvent event
        left join UserAccount actor on actor.id = event.actorUserId
          and actor.institutionId = :institutionId
        where event.institutionId = :institutionId
          and (:action is null or event.action = :action)
          and (:resource is null or event.resource = :resource)
          and (:deviceType is null or event.deviceType = :deviceType)
          and (:browser is null or event.browser = :browser)
          and (:operatingSystem is null or event.operatingSystem = :operatingSystem)
          and (:fromInstant is null or event.occurredAt >= :fromInstant)
          and (:toInstant is null or event.occurredAt < :toInstant)
          and (:actorQuery is null or
            lower(concat(coalesce(actor.firstName, ''), concat(' ', coalesce(actor.lastName, ''))))
              like lower(concat('%', :actorQuery, '%')) or
            lower(coalesce(actor.email, '')) like lower(concat('%', :actorQuery, '%')))
          and (:query is null or
            lower(event.action) like lower(concat('%', :query, '%')) or
            lower(event.resource) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.resourceId, '')) like lower(concat('%', :query, '%')) or
            lower(event.details) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.clientIp, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.deviceType, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.browser, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.operatingSystem, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.location, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.changesJson, '')) like lower(concat('%', :query, '%')) or
            lower(concat(coalesce(actor.firstName, ''), concat(' ', coalesce(actor.lastName, ''))))
              like lower(concat('%', :query, '%')) or
            lower(coalesce(actor.email, '')) like lower(concat('%', :query, '%')))
        """)
    Page<AuditEvent> searchFiltered(
        @Param("institutionId") UUID institutionId,
        @Param("query") String query,
        @Param("actorQuery") String actorQuery,
        @Param("action") String action,
        @Param("resource") String resource,
        @Param("deviceType") String deviceType,
        @Param("browser") String browser,
        @Param("operatingSystem") String operatingSystem,
        @Param("fromInstant") Instant fromInstant,
        @Param("toInstant") Instant toInstant,
        Pageable pageable);

    @Query("""
        select event from AuditEvent event
        left join UserAccount actor on actor.id = event.actorUserId
          and actor.institutionId = :institutionId
        where event.institutionId = :institutionId
          and (:action is null or event.action = :action)
          and (:resource is null or event.resource = :resource)
          and (:deviceType is null or event.deviceType = :deviceType)
          and (:browser is null or event.browser = :browser)
          and (:operatingSystem is null or event.operatingSystem = :operatingSystem)
          and (:fromInstant is null or event.occurredAt >= :fromInstant)
          and (:toInstant is null or event.occurredAt < :toInstant)
          and (:actorQuery is null or
            lower(concat(coalesce(actor.firstName, ''), concat(' ', coalesce(actor.lastName, ''))))
              like lower(concat('%', :actorQuery, '%')) or
            lower(coalesce(actor.email, '')) like lower(concat('%', :actorQuery, '%')))
          and (:query is null or
            lower(event.action) like lower(concat('%', :query, '%')) or
            lower(event.resource) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.resourceId, '')) like lower(concat('%', :query, '%')) or
            lower(event.details) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.clientIp, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.deviceType, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.browser, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.operatingSystem, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.location, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(event.changesJson, '')) like lower(concat('%', :query, '%')) or
            lower(concat(coalesce(actor.firstName, ''), concat(' ', coalesce(actor.lastName, ''))))
              like lower(concat('%', :query, '%')) or
            lower(coalesce(actor.email, '')) like lower(concat('%', :query, '%')))
        order by event.occurredAt desc
        """)
    List<AuditEvent> findAllForExportFiltered(
        @Param("institutionId") UUID institutionId,
        @Param("query") String query,
        @Param("actorQuery") String actorQuery,
        @Param("action") String action,
        @Param("resource") String resource,
        @Param("deviceType") String deviceType,
        @Param("browser") String browser,
        @Param("operatingSystem") String operatingSystem,
        @Param("fromInstant") Instant fromInstant,
        @Param("toInstant") Instant toInstant,
        Pageable pageable);

    @Query("select distinct event.action from AuditEvent event "
        + "where event.institutionId = :institutionId order by event.action")
    List<String> findDistinctActions(@Param("institutionId") UUID institutionId);

    @Query("select distinct event.resource from AuditEvent event "
        + "where event.institutionId = :institutionId order by event.resource")
    List<String> findDistinctResources(@Param("institutionId") UUID institutionId);

    @Query("select distinct event.deviceType from AuditEvent event "
        + "where event.institutionId = :institutionId and event.deviceType is not null "
        + "order by event.deviceType")
    List<String> findDistinctDeviceTypes(@Param("institutionId") UUID institutionId);

    @Query("select distinct event.browser from AuditEvent event "
        + "where event.institutionId = :institutionId and event.browser is not null "
        + "order by event.browser")
    List<String> findDistinctBrowsers(@Param("institutionId") UUID institutionId);

    @Query("select distinct event.operatingSystem from AuditEvent event "
        + "where event.institutionId = :institutionId and event.operatingSystem is not null "
        + "order by event.operatingSystem")
    List<String> findDistinctOperatingSystems(@Param("institutionId") UUID institutionId);
}
