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
            or (:queue = 'OFFERS' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.APPROVED,
                com.server.TIMS.admissions.domain.AdmissionStage.OFFER_ISSUED,
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.WAITLISTED,
                com.server.TIMS.admissions.domain.AdmissionStage.DECLINED))
            or (:queue = 'MATRICULATION' and application.stage in (
                com.server.TIMS.admissions.domain.AdmissionStage.ACCEPTED,
                com.server.TIMS.admissions.domain.AdmissionStage.ENROLLED)))
        """)
    Page<AdmissionApplication> search(@Param("institutionId") UUID institutionId,
                                     @Param("query") String query, @Param("stage") AdmissionStage stage,
                                     @Param("intake") String intake, @Param("programmeId") UUID programmeId,
                                     @Param("queue") String queue,
                                     @Param("verifiedStatus") AdmissionDocumentStatus verifiedStatus, Pageable pageable);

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
