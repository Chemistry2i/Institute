package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    Optional<UserAccount> findByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRoles_Name(String roleName);
    Optional<UserAccount> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from UserAccount user where user.id = :id and user.institutionId = :institutionId")
    Optional<UserAccount> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    Optional<UserAccount> findByEmailIgnoreCaseAndInstitutionId(String email, UUID institutionId);
    @Query("""
        select distinct user from UserAccount user
        join Student student on student.accountId = user.id
        where user.institutionId = :institutionId
          and student.institutionId = :institutionId
          and lower(student.studentNumber) = lower(:studentNumber)
        """)
    Optional<UserAccount> findByStudentNumberIgnoreCaseAndInstitutionId(
        @Param("studentNumber") String studentNumber, @Param("institutionId") UUID institutionId);
    boolean existsByInstitutionIdAndId(UUID institutionId, UUID id);
    Page<UserAccount> findAllByInstitutionId(UUID institutionId, Pageable pageable);
    java.util.List<UserAccount> findAllByInstitutionIdAndIdIn(UUID institutionId, java.util.Collection<UUID> ids);
    java.util.List<UserAccount> findAllByInstitutionIdAndRoles_Name(UUID institutionId, String roleName);
    long countByInstitutionId(UUID institutionId);
    long countByInstitutionIdAndActiveTrue(UUID institutionId);

    @Query("""
        select distinct user from UserAccount user
        join user.roles role
        where user.institutionId = :institutionId and user.active = true and role.name = :roleName
        order by user.firstName, user.lastName
        """)
    java.util.List<UserAccount> findActiveByInstitutionAndRole(
        @Param("institutionId") UUID institutionId, @Param("roleName") String roleName);

    @Query("""
        select count(distinct user.id) from UserAccount user
        join user.roles role
        where user.institutionId = :institutionId and user.active = true and role.name = :roleName
        """)
    long countActiveByInstitutionAndRole(
        @Param("institutionId") UUID institutionId, @Param("roleName") String roleName);

    @Query("""
        select user from UserAccount user
        where user.institutionId = :institutionId and user.active = true
        order by user.firstName, user.lastName
        """)
    java.util.List<UserAccount> findActiveByInstitution(@Param("institutionId") UUID institutionId);

    @Query("""
        select user from UserAccount user
        where user.institutionId = :institutionId
          and (:query is null or
            lower(user.email) like lower(concat('%', :query, '%')) or
            lower(user.firstName) like lower(concat('%', :query, '%')) or
            lower(user.lastName) like lower(concat('%', :query, '%')))
        """)
    Page<UserAccount> searchByInstitution(@Param("institutionId") UUID institutionId,
                                           @Param("query") String query, Pageable pageable);

    @Query("""
        select distinct user from UserAccount user
        left join StaffProfile profile on profile.accountId = user.id and profile.institutionId = user.institutionId
        left join user.roles role
        where user.institutionId = :institutionId
          and (profile.id is not null or (role is not null and role.name not in ('STUDENT', 'PARENT_SPONSOR')))
          and (:query is null or
            lower(user.email) like lower(concat('%', :query, '%')) or
            lower(user.firstName) like lower(concat('%', :query, '%')) or
            lower(user.lastName) like lower(concat('%', :query, '%')) or
            lower(coalesce(profile.employeeNumber, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(profile.jobTitle, '')) like lower(concat('%', :query, '%')))
          and (:academicUnitId is null or profile.primaryAcademicUnitId = :academicUnitId)
          and (:employmentType is null or lower(profile.employmentType) = lower(:employmentType))
          and (:employmentStatus is null or profile.employmentStatus = :employmentStatus)
          and (:roleName is null or role.name = :roleName)
        """)
    Page<UserAccount> searchStaffByInstitution(
        @Param("institutionId") UUID institutionId,
        @Param("query") String query,
        @Param("academicUnitId") UUID academicUnitId,
        @Param("employmentType") String employmentType,
        @Param("employmentStatus") com.server.TIMS.identity.domain.StaffEmploymentStatus employmentStatus,
        @Param("roleName") String roleName,
        Pageable pageable);

    @Query("""
        select distinct user from UserAccount user
        join StaffProfile profile on profile.accountId = user.id and profile.institutionId = user.institutionId
        left join user.roles role
        where user.institutionId = :institutionId
          and profile.primaryAcademicUnitId in :allowedUnitIds
          and (:query is null or
            lower(user.email) like lower(concat('%', :query, '%')) or
            lower(user.firstName) like lower(concat('%', :query, '%')) or
            lower(user.lastName) like lower(concat('%', :query, '%')) or
            lower(coalesce(profile.employeeNumber, '')) like lower(concat('%', :query, '%')) or
            lower(coalesce(profile.jobTitle, '')) like lower(concat('%', :query, '%')))
          and (:academicUnitId is null or profile.primaryAcademicUnitId = :academicUnitId)
          and (:employmentType is null or lower(profile.employmentType) = lower(:employmentType))
          and (:employmentStatus is null or profile.employmentStatus = :employmentStatus)
          and (:roleName is null or role.name = :roleName)
        """)
    Page<UserAccount> searchStaffByInstitutionScoped(
        @Param("institutionId") UUID institutionId,
        @Param("allowedUnitIds") java.util.Collection<UUID> allowedUnitIds,
        @Param("query") String query,
        @Param("academicUnitId") UUID academicUnitId,
        @Param("employmentType") String employmentType,
        @Param("employmentStatus") com.server.TIMS.identity.domain.StaffEmploymentStatus employmentStatus,
        @Param("roleName") String roleName,
        Pageable pageable);

    @Query("""
        select distinct user from UserAccount user
        left join user.roles role
        where user.institutionId = :institutionId
          and (:query is null or
            lower(user.email) like lower(concat('%', :query, '%')) or
            lower(user.firstName) like lower(concat('%', :query, '%')) or
            lower(user.lastName) like lower(concat('%', :query, '%')))
          and (:active is null or user.active = :active)
          and (:roleName is null or role.name = :roleName)
        """)
    Page<UserAccount> searchUsersByInstitution(
        @Param("institutionId") UUID institutionId,
        @Param("query") String query,
        @Param("active") Boolean active,
        @Param("roleName") String roleName,
        Pageable pageable);
}
