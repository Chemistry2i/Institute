package com.server.TIMS.governance.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.domain.AuthorityDelegation;
import com.server.TIMS.governance.repository.AuthorityDelegationRepository;
import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class OrganisationalScopeService {
    private final UserAccountRepository users;
    private final AcademicUnitRepository academicUnits;
    private final ProgrammeRepository programmes;
    private final CourseOfferingRepository offerings;
    private final StaffLeadershipAppointmentRepository leadershipAppointments;
    private final AuthorityDelegationRepository delegations;

    public OrganisationalScopeService(
            UserAccountRepository users,
            AcademicUnitRepository academicUnits,
            ProgrammeRepository programmes,
            CourseOfferingRepository offerings,
            StaffLeadershipAppointmentRepository leadershipAppointments,
            AuthorityDelegationRepository delegations) {
        this.users = users;
        this.academicUnits = academicUnits;
        this.programmes = programmes;
        this.offerings = offerings;
        this.leadershipAppointments = leadershipAppointments;
        this.delegations = delegations;
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.ScopeSummaryResponse currentScope() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        UserAccount user = users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .orElseThrow(() -> new AccessDeniedException("Authenticated user not found in institution"));

        boolean unrestricted = authentication.getAuthorities().stream().anyMatch(auth -> {
            String authority = auth.getAuthority();
            return "ROLE_SUPER_ADMINISTRATOR".equals(authority)
                || "administration:manage".equals(authority)
                || "academic:write".equals(authority);
        });

        List<AcademicUnit> allUnits = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
        LocalDate today = LocalDate.now();
        List<StaffLeadershipAppointment> activeLeadership = leadershipAppointments
            .findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, user.getId())
            .stream()
            .filter(app -> app.isActive()
                && !app.getStartsOn().isAfter(today)
                && (app.getEndsOn() == null || !app.getEndsOn().isBefore(today)))
            .toList();

        Set<UUID> deanUnitIds = new LinkedHashSet<>();
        Set<UUID> hodUnitIds = new LinkedHashSet<>();
        Set<UUID> coordinatorUnitIds = new LinkedHashSet<>();
        Set<UUID> directlyAssignedProgrammeIds = new LinkedHashSet<>();
        for (StaffLeadershipAppointment appointment : activeLeadership) {
            if (appointment.getProgrammeId() != null) {
                directlyAssignedProgrammeIds.add(appointment.getProgrammeId());
            }
            if (appointment.getAcademicUnitId() == null) continue;
            if (appointment.getPosition() == StaffLeadershipPosition.DEAN_OF_FACULTY
                || appointment.getPosition() == StaffLeadershipPosition.DEPUTY_DEAN) {
                deanUnitIds.add(appointment.getAcademicUnitId());
            } else if (appointment.getPosition() == StaffLeadershipPosition.HEAD_OF_DEPARTMENT) {
                hodUnitIds.add(appointment.getAcademicUnitId());
            } else if (appointment.getPosition() == StaffLeadershipPosition.EXAMINATION_COORDINATOR
                || appointment.getPosition() == StaffLeadershipPosition.TIMETABLE_COORDINATOR) {
                coordinatorUnitIds.add(appointment.getAcademicUnitId());
            }
        }

        List<AuthorityDelegation> activeDelegations = delegations
            .findAllByInstitutionIdAndDelegateAccountIdAndActiveTrueAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
                institutionId, user.getId(), today, today);

        Set<String> delegatedPermissions = new LinkedHashSet<>();
        Set<UUID> delegatedUnits = new LinkedHashSet<>();
        for (AuthorityDelegation delegation : activeDelegations) {
            if (delegation.getAcademicUnitId() != null) {
                delegatedUnits.add(delegation.getAcademicUnitId());
            }
            if (delegation.getPermissionsCsv() != null) {
                Arrays.stream(delegation.getPermissionsCsv().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(delegatedPermissions::add);
            }
        }

        Set<UUID> accessibleUnitIds = new LinkedHashSet<>();
        if (unrestricted) {
            allUnits.forEach(unit -> accessibleUnitIds.add(unit.getId()));
        } else {
            accessibleUnitIds.addAll(deanUnitIds);
            accessibleUnitIds.addAll(hodUnitIds);
            accessibleUnitIds.addAll(coordinatorUnitIds);
            accessibleUnitIds.addAll(delegatedUnits);
            // Expand Faculty/School units to include all child departments
            boolean added = true;
            while (added) {
                added = false;
                for (AcademicUnit unit : allUnits) {
                    if (unit.getParentUnitId() != null
                        && accessibleUnitIds.contains(unit.getParentUnitId())
                        && accessibleUnitIds.add(unit.getId())) {
                        added = true;
                    }
                }
            }
        }

        List<GovernanceDtos.UnitOption> accessibleOptions = allUnits.stream()
            .filter(unit -> accessibleUnitIds.contains(unit.getId()))
            .map(this::toUnitOption)
            .toList();
        Set<UUID> accessibleProgrammeIds = programmes.findAllByInstitutionId(institutionId).stream()
            .filter(programme -> unrestricted || directlyAssignedProgrammeIds.contains(programme.getId())
                || (programme.getDepartmentId() != null && accessibleUnitIds.contains(programme.getDepartmentId())))
            .map(com.server.TIMS.academic.domain.Programme::getId)
            .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        List<GovernanceDtos.UnitOption> deanOptions = allUnits.stream()
            .filter(unit -> unrestricted
                ? unit.getType().name().equals("FACULTY") || unit.getType().name().equals("SCHOOL")
                : deanUnitIds.contains(unit.getId()))
            .map(this::toUnitOption)
            .toList();
        List<GovernanceDtos.UnitOption> hodOptions = allUnits.stream()
            .filter(unit -> unrestricted
                ? unit.getType().name().equals("DEPARTMENT")
                : hodUnitIds.contains(unit.getId()))
            .map(this::toUnitOption)
            .toList();

        return new GovernanceDtos.ScopeSummaryResponse(
            user.getId(), unrestricted, accessibleOptions, accessibleProgrammeIds,
            deanOptions, hodOptions, delegatedPermissions);
    }

    public void assertCanAccessUnit(UUID academicUnitId) {
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        if (scope.unrestricted()) return;
        if (academicUnitId == null) {
            throw new AccessDeniedException("This action requires an academic-unit scope");
        }
        boolean allowed = scope.accessibleUnits().stream().anyMatch(unit -> unit.id().equals(academicUnitId));
        if (!allowed) {
            throw new AccessDeniedException("Your leadership or delegation scope does not include this academic unit");
        }
    }

    public void assertCanAccessProgramme(UUID programmeId) {
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        if (scope.unrestricted()) return;
        if (programmeId == null || !scope.accessibleProgrammes().contains(programmeId)) {
            throw new AccessDeniedException("Your appointment or delegation does not include this programme");
        }
    }

    public void assertCanAccessOffering(UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var offering = offerings.findByIdAndInstitutionId(offeringId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "examinations:institution:manage".equals(authority.getAuthority()))) {
            return;
        }
        assertCanAccessProgramme(offering.getProgrammeId());
    }

    public void assertAppointmentForOffering(StaffLeadershipPosition position, UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        if (scope.unrestricted()) return;
        var offering = offerings.findByIdAndInstitutionId(offeringId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        var programme = programmes.findByIdAndInstitutionId(offering.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        Set<UUID> departmentPath = new LinkedHashSet<>();
        Map<UUID, AcademicUnit> allUnits = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId)
            .stream().collect(java.util.stream.Collectors.toMap(AcademicUnit::getId, unit -> unit));
        UUID currentUnitId = programme.getDepartmentId();
        while (currentUnitId != null && departmentPath.add(currentUnitId)) {
            AcademicUnit current = allUnits.get(currentUnitId);
            currentUnitId = current == null ? null : current.getParentUnitId();
        }
        LocalDate today = LocalDate.now();
        boolean appointed = leadershipAppointments
            .findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, scope.accountId())
            .stream()
            .filter(appointment -> appointment.getPosition() == position && appointment.isActiveOn(today))
            .anyMatch(appointment -> appointment.getProgrammeId() != null
                ? appointment.getProgrammeId().equals(programme.getId())
                : appointment.getAcademicUnitId() != null
                    && (position == StaffLeadershipPosition.HEAD_OF_DEPARTMENT
                        ? appointment.getAcademicUnitId().equals(programme.getDepartmentId())
                        : departmentPath.contains(appointment.getAcademicUnitId())));
        if (!appointed) {
            throw new AccessDeniedException("Your active appointment does not authorize this approval stage");
        }
    }

    @Transactional(readOnly = true)
    public UUID approvalUnitForProgramme(UUID programmeId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var programme = programmes.findByIdAndInstitutionId(programmeId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        if (programme.getDepartmentId() == null) {
            throw new IllegalArgumentException("Assign the programme to a department before configuring result approvals");
        }
        AcademicUnit department = academicUnits.findByIdAndInstitutionId(programme.getDepartmentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme department not found"));
        if (department.getType() != AcademicUnitType.DEPARTMENT || department.getParentUnitId() == null) {
            throw new IllegalArgumentException("Programme department must belong to a faculty or school");
        }
        AcademicUnit parent = academicUnits.findByIdAndInstitutionId(department.getParentUnitId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme department parent not found"));
        if (parent.getType() != AcademicUnitType.FACULTY && parent.getType() != AcademicUnitType.SCHOOL) {
            throw new IllegalArgumentException("Programme department must belong to a faculty or school");
        }
        return parent.getId();
    }

    public Set<UUID> accessibleUnitIdSet() {
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        Set<UUID> ids = new LinkedHashSet<>();
        scope.accessibleUnits().forEach(unit -> ids.add(unit.id()));
        return ids;
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Set<UUID>> scopedUnitIdsIfRestricted() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        if (scope.unrestricted()) {
            return java.util.Optional.empty();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        scope.accessibleUnits().forEach(unit -> ids.add(unit.id()));
        return java.util.Optional.of(ids);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Set<UUID>> scopedProgrammeIdsIfRestricted() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        return scope.unrestricted()
            ? java.util.Optional.empty()
            : java.util.Optional.of(new LinkedHashSet<>(scope.accessibleProgrammes()));
    }

    private GovernanceDtos.UnitOption toUnitOption(AcademicUnit unit) {
        return new GovernanceDtos.UnitOption(
            unit.getId(), unit.getCode(), unit.getName(), unit.getType().name(), unit.getParentUnitId());
    }
}
