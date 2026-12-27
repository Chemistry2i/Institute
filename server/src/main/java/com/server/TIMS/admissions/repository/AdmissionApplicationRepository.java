package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionApplicationRepository extends JpaRepository<AdmissionApplication, UUID>, JpaSpecificationExecutor<AdmissionApplication> {
    interface MonthlyAdmissionCohort {
        Integer getTrendYear();
        Integer getTrendMonth();
        Long getApplications();
        Long getEnrolledApplications();
    }

    Optional<AdmissionApplication> findByReferenceAndInstitutionId(String reference, UUID institutionId);
    Optional<AdmissionApplication> findByInstitutionIdAndAdmissionLetterVerificationCode(
        UUID institutionId, String admissionLetterVerificationCode);
    Optional<AdmissionApplication> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndReference(UUID institutionId, String reference);

    @Query("""
        select case when count(application) > 0 then true else false end
        from AdmissionApplication application
        where application.institutionId = :institutionId
          and (lower(application.email) = lower(:email)
            or application.phone = :phone
            or (:nationalId is not null and upper(application.nationalId) = upper(:nationalId))
            or (:passportNumber is not null and upper(application.passportNumber) = upper(:passportNumber)))
        """)
    boolean existsDuplicateApplicant(@Param("institutionId") UUID institutionId,
        @Param("email") String email, @Param("phone") String phone,
        @Param("nationalId") String nationalId, @Param("passportNumber") String passportNumber);

    @Query("""
        select application from AdmissionApplication application
        where application.institutionId = :institutionId
          and (lower(application.email) = lower(:email)
            or application.phone = :phone
            or (:nationalId is not null and upper(application.nationalId) = upper(:nationalId))
            or (:passportNumber is not null and upper(application.passportNumber) = upper(:passportNumber)))
        """)
    List<AdmissionApplication> findDuplicateApplicants(@Param("institutionId") UUID institutionId,
        @Param("email") String email, @Param("phone") String phone,
        @Param("nationalId") String nationalId, @Param("passportNumber") String passportNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from AdmissionApplication application where application.id = :id and application.institutionId = :institutionId")
    Optional<AdmissionApplication> findForUpdateByIdAndInstitutionId(@Param("id") UUID id,
                                                                      @Param("institutionId") UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from AdmissionApplication application where application.reference = :reference and application.institutionId = :institutionId")
    Optional<AdmissionApplication> findForUpdateByReferenceAndInstitutionId(
        @Param("reference") String reference, @Param("institutionId") UUID institutionId);

    @Query("""
        select distinct application from AdmissionApplication application
        left join application.choices choice
        where application.institutionId = :institutionId
          and (:query is null or
            lower(application.reference) like lower(concat('%', :query, '%')) or
            lower(application.firstName) like lower(concat('%', :query, '%')) or
            lower(application.lastName) like lower(concat('%', :query, '%')) or
            lower(application.email) like lower(concat('%', :query, '%')) or
            lower(choice.programme.name) like lower(concat('%', :query, '%')))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or choice.programme.id = :programmeId)
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.SUBMITTED,
                com.server.TIMS.admissions.domain.AdmissionStage.SCREENING,
                com.server.TIMS.admissions.domain.AdmissionStage.FACULTY_REVIEW))
            or (:queue = 'DOCUMENTS' and (application.stage = com.server.TIMS.admissions.domain.AdmissionStage.DOCUMENTS_PENDING
                or exists (select document.id from AdmissionDocument document
                    where document.application = application and document.required = true
                    and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and (application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.APPROVED,
                com.server.TIMS.admissions.domain.AdmissionStage.OFFER_ISSUED,
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.WAITLISTED,
                com.server.TIMS.admissions.domain.AdmissionStage.DECLINED)
                or (application.stage in (
                    com.server.TIMS.admissions.domain.AdmissionStage.DOCUMENTS_PENDING,
                    com.server.TIMS.admissions.domain.AdmissionStage.SCREENING)
                    and application.offeredChoice is not null)))
            or (:queue = 'MATRICULATION' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED)))
        """)
    Page<AdmissionApplication> search(@Param("institutionId") UUID institutionId,
                                     @Param("query") String query, @Param("stage") AdmissionStage stage,
                                     @Param("intake") String intake, @Param("programmeId") UUID programmeId,
                                     @Param("queue") String queue,
                                     @Param("verifiedStatus") AdmissionDocumentStatus verifiedStatus, Pageable pageable);

    @Query("""
        select distinct application from AdmissionApplication application
        left join application.choices choice
        where application.institutionId = :institutionId
          and (:query is null or
            lower(application.reference) like lower(concat('%', :query, '%')) or
            lower(application.firstName) like lower(concat('%', :query, '%')) or
            lower(application.lastName) like lower(concat('%', :query, '%')) or
            lower(application.email) like lower(concat('%', :query, '%')) or
            lower(choice.programme.name) like lower(concat('%', :query, '%')))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or choice.programme.id = :programmeId)
          and (:restricted = false or application.offeredChoice.programme.departmentId in :allowedDepartmentIds
            or exists (select scopedChoice.id from AdmissionProgrammeChoice scopedChoice
                where scopedChoice.application = application
                  and scopedChoice.programme.departmentId in :allowedDepartmentIds))
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.SUBMITTED,
                com.server.TIMS.admissions.domain.AdmissionStage.SCREENING,
                com.server.TIMS.admissions.domain.AdmissionStage.FACULTY_REVIEW))
            or (:queue = 'DOCUMENTS' and (application.stage = com.server.TIMS.admissions.domain.AdmissionStage.DOCUMENTS_PENDING
                or exists (select document.id from AdmissionDocument document
                    where document.application = application and document.required = true
                    and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and (application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.APPROVED,
                com.server.TIMS.admissions.domain.AdmissionStage.OFFER_ISSUED,
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.WAITLISTED,
                com.server.TIMS.admissions.domain.AdmissionStage.DECLINED)
                or (application.stage in (
                    com.server.TIMS.admissions.domain.AdmissionStage.DOCUMENTS_PENDING,
                    com.server.TIMS.admissions.domain.AdmissionStage.SCREENING)
                    and application.offeredChoice is not null)))
            or (:queue = 'MATRICULATION' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED)))
          and (:cursorCreatedAt is null or application.createdAt < :cursorCreatedAt
            or (application.createdAt = :cursorCreatedAt and application.id < :cursorId))
        order by application.createdAt desc, application.id desc
        """)
    List<AdmissionApplication> searchCursor(@Param("institutionId") UUID institutionId,
                                           @Param("query") String query,
                                           @Param("stage") AdmissionStage stage,
                                           @Param("intake") String intake,
                                           @Param("programmeId") UUID programmeId,
                                           @Param("queue") String queue,
                                           @Param("verifiedStatus") AdmissionDocumentStatus verifiedStatus,
                                           @Param("restricted") boolean restricted,
                                           @Param("allowedDepartmentIds") java.util.Collection<UUID> allowedDepartmentIds,
                                           @Param("cursorCreatedAt") java.time.Instant cursorCreatedAt,
                                           @Param("cursorId") UUID cursorId,
                                           Pageable pageable);

    @Query(value = """
        select application.* from admission_applications application
        where application.institution_id = :institutionId
          and (match(application.reference, application.first_name, application.last_name, application.email)
            against (:query in natural language mode) > 0
            or application.institution_id = :institutionId
              and exists (select 1 from admission_programme_choices matchedChoice
                join programmes matchedProgramme on matchedProgramme.id = matchedChoice.programme_id
                where matchedChoice.application_id = application.id
                  and matchedChoice.institution_id = :institutionId
                  and matchedProgramme.institution_id = :institutionId
                  and match(matchedProgramme.code, matchedProgramme.name)
                    against (:query in natural language mode) > 0))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or exists (select 1 from admission_programme_choices filteredChoice
                where filteredChoice.application_id = application.id
                  and filteredChoice.institution_id = :institutionId
                  and filteredChoice.programme_id = :programmeId))
          and (:restricted = false or exists (select 1 from admission_programme_choices scopedChoice
                join programmes scopedProgramme on scopedProgramme.id = scopedChoice.programme_id
                where scopedChoice.application_id = application.id
                  and scopedChoice.institution_id = :institutionId
                  and scopedProgramme.institution_id = :institutionId
                  and scopedProgramme.department_id in (:allowedDepartmentIds))
            or exists (select 1 from admission_programme_choices offeredChoice
                join programmes offeredProgramme on offeredProgramme.id = offeredChoice.programme_id
                where offeredChoice.id = application.offered_choice_id
                  and offeredChoice.institution_id = :institutionId
                  and offeredProgramme.institution_id = :institutionId
                  and offeredProgramme.department_id in (:allowedDepartmentIds)))
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in ('SUBMITTED', 'SCREENING', 'FACULTY_REVIEW'))
            or (:queue = 'DOCUMENTS' and (application.stage = 'DOCUMENTS_PENDING'
                or exists (select 1 from admission_documents document
                    where document.application_id = application.id
                      and document.institution_id = :institutionId
                      and document.required = true and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and (application.stage in ('APPROVED', 'OFFER_ISSUED', 'ACCEPTED', 'WAITLISTED', 'DECLINED')
                or (application.stage in ('DOCUMENTS_PENDING', 'SCREENING')
                    and application.offered_choice_id is not null)))
            or (:queue = 'MATRICULATION' and application.stage in ('ACCEPTED', 'ENROLLED')))
        order by application.created_at desc, application.id desc
        """,
        countQuery = """
        select count(*) from admission_applications application
        where application.institution_id = :institutionId
          and (match(application.reference, application.first_name, application.last_name, application.email)
            against (:query in natural language mode) > 0
            or exists (select 1 from admission_programme_choices matchedChoice
                join programmes matchedProgramme on matchedProgramme.id = matchedChoice.programme_id
                where matchedChoice.application_id = application.id
                  and matchedChoice.institution_id = :institutionId
                  and matchedProgramme.institution_id = :institutionId
                  and match(matchedProgramme.code, matchedProgramme.name)
                    against (:query in natural language mode) > 0))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or exists (select 1 from admission_programme_choices filteredChoice
                where filteredChoice.application_id = application.id
                  and filteredChoice.institution_id = :institutionId
                  and filteredChoice.programme_id = :programmeId))
          and (:restricted = false or exists (select 1 from admission_programme_choices scopedChoice
                join programmes scopedProgramme on scopedProgramme.id = scopedChoice.programme_id
                where scopedChoice.application_id = application.id
                  and scopedChoice.institution_id = :institutionId
                  and scopedProgramme.institution_id = :institutionId
                  and scopedProgramme.department_id in (:allowedDepartmentIds))
            or exists (select 1 from admission_programme_choices offeredChoice
                join programmes offeredProgramme on offeredProgramme.id = offeredChoice.programme_id
                where offeredChoice.id = application.offered_choice_id
                  and offeredChoice.institution_id = :institutionId
                  and offeredProgramme.institution_id = :institutionId
                  and offeredProgramme.department_id in (:allowedDepartmentIds)))
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in ('SUBMITTED', 'SCREENING', 'FACULTY_REVIEW'))
            or (:queue = 'DOCUMENTS' and (application.stage = 'DOCUMENTS_PENDING'
                or exists (select 1 from admission_documents document
                    where document.application_id = application.id
                      and document.institution_id = :institutionId
                      and document.required = true and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and (application.stage in ('APPROVED', 'OFFER_ISSUED', 'ACCEPTED', 'WAITLISTED', 'DECLINED')
                or (application.stage in ('DOCUMENTS_PENDING', 'SCREENING')
                    and application.offered_choice_id is not null)))
            or (:queue = 'MATRICULATION' and application.stage in ('ACCEPTED', 'ENROLLED')))
        """,
        nativeQuery = true)
    Page<AdmissionApplication> searchFullText(@Param("institutionId") String institutionId,
                                              @Param("query") String query,
                                              @Param("stage") String stage,
                                              @Param("intake") String intake,
                                              @Param("programmeId") String programmeId,
                                              @Param("queue") String queue,
                                              @Param("verifiedStatus") String verifiedStatus,
                                              @Param("restricted") boolean restricted,
                                              @Param("allowedDepartmentIds") java.util.Collection<String> allowedDepartmentIds,
                                              Pageable pageable);

    @Query(value = """
        select application.* from admission_applications application
        where application.institution_id = :institutionId
          and (match(application.reference, application.first_name, application.last_name, application.email)
            against (:query in natural language mode) > 0
            or exists (select 1 from admission_programme_choices matchedChoice
                join programmes matchedProgramme on matchedProgramme.id = matchedChoice.programme_id
                where matchedChoice.application_id = application.id
                  and matchedChoice.institution_id = :institutionId
                  and matchedProgramme.institution_id = :institutionId
                  and match(matchedProgramme.code, matchedProgramme.name)
                    against (:query in natural language mode) > 0))
          and (:stage is null or application.stage = :stage)
          and (:intake is null or application.intake = :intake)
          and (:programmeId is null or exists (select 1 from admission_programme_choices filteredChoice
                where filteredChoice.application_id = application.id
                  and filteredChoice.institution_id = :institutionId
                  and filteredChoice.programme_id = :programmeId))
          and (:restricted = false or exists (select 1 from admission_programme_choices scopedChoice
                join programmes scopedProgramme on scopedProgramme.id = scopedChoice.programme_id
                where scopedChoice.application_id = application.id
                  and scopedChoice.institution_id = :institutionId
                  and scopedProgramme.institution_id = :institutionId
                  and scopedProgramme.department_id in (:allowedDepartmentIds))
            or exists (select 1 from admission_programme_choices offeredChoice
                join programmes offeredProgramme on offeredProgramme.id = offeredChoice.programme_id
                where offeredChoice.id = application.offered_choice_id
                  and offeredChoice.institution_id = :institutionId
                  and offeredProgramme.institution_id = :institutionId
                  and offeredProgramme.department_id in (:allowedDepartmentIds)))
          and (:queue is null
            or (:queue = 'REVIEW' and application.stage in ('SUBMITTED', 'SCREENING', 'FACULTY_REVIEW'))
            or (:queue = 'DOCUMENTS' and (application.stage = 'DOCUMENTS_PENDING'
                or exists (select 1 from admission_documents document
                    where document.application_id = application.id
                      and document.institution_id = :institutionId
                      and document.required = true and document.status <> :verifiedStatus)))
            or (:queue = 'OFFERS' and (application.stage in ('APPROVED', 'OFFER_ISSUED', 'ACCEPTED', 'WAITLISTED', 'DECLINED')
                or (application.stage in ('DOCUMENTS_PENDING', 'SCREENING')
                    and application.offered_choice_id is not null)))
            or (:queue = 'MATRICULATION' and application.stage in ('ACCEPTED', 'ENROLLED')))
          and (:cursorCreatedAt is null or application.created_at < :cursorCreatedAt
            or (application.created_at = :cursorCreatedAt and application.id < :cursorId))
        order by application.created_at desc, application.id desc
        """, nativeQuery = true)
    List<AdmissionApplication> searchCursorFullText(@Param("institutionId") String institutionId,
                                                    @Param("query") String query,
                                                    @Param("stage") String stage,
                                                    @Param("intake") String intake,
                                                    @Param("programmeId") String programmeId,
                                                    @Param("queue") String queue,
                                                    @Param("verifiedStatus") String verifiedStatus,
                                                    @Param("restricted") boolean restricted,
                                                    @Param("allowedDepartmentIds") java.util.Collection<String> allowedDepartmentIds,
                                                    @Param("cursorCreatedAt") java.time.Instant cursorCreatedAt,
                                                    @Param("cursorId") String cursorId,
                                                    Pageable pageable);

    long countByInstitutionIdAndStage(UUID institutionId, AdmissionStage stage);
    long countByInstitutionId(UUID institutionId);
    long countByInstitutionIdAndIntake(UUID institutionId, String intake);
    long countByInstitutionIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
        UUID institutionId, java.time.Instant start, java.time.Instant end);
    @Query("""
        select function('year', application.createdAt) as trendYear,
               function('month', application.createdAt) as trendMonth,
               count(application.id) as applications,
               sum(case when application.stage = com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED
                   then 1 else 0 end) as enrolledApplications
        from AdmissionApplication application
        where application.institutionId = :institutionId
          and application.createdAt >= :from and application.createdAt < :to
        group by function('year', application.createdAt), function('month', application.createdAt)
        """)
    List<MonthlyAdmissionCohort> monthlyCohorts(@Param("institutionId") UUID institutionId,
        @Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
    List<AdmissionApplication> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<AdmissionApplication> findAllByInstitutionIdAndApplicantAccountIdOrderByCreatedAtDesc(
        UUID institutionId, UUID applicantAccountId);

    @Query("select count(distinct application.id) from AdmissionApplication application join application.choices choice where application.institutionId = :institutionId and application.intake = :intake and choice.programme.id = :programmeId")
    long countByIntakeAndProgramme(@Param("institutionId") UUID institutionId, @Param("intake") String intake, @Param("programmeId") UUID programmeId);

    @Query("""
        select count(application.id) from AdmissionApplication application
        where application.institutionId = :institutionId
          and lower(application.intake) = lower(:intake)
          and application.offeredChoice is not null
          and application.offeredChoice.programme.id = :programmeId
          and application.stage in (
              com.server.TIMS.admissions.domain.AdmissionStage.OFFER_ISSUED,
              com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
              com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED)
        """)
    long countOccupiedSeats(@Param("institutionId") UUID institutionId,
                            @Param("intake") String intake,
                            @Param("programmeId") UUID programmeId);
}
