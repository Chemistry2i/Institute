package com.server.TIMS.governance.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.domain.AuthorityDelegation;
import com.server.TIMS.governance.repository.AuthorityDelegationRepository;
import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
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
import java.util.Set;
import java.util.UUID;

@Service
public class OrganisationalScopeService {
    private final UserAccountRepository users;
    private final AcademicUnitRepository academicUnits;
    private final StaffLeadershipAppointmentRepository leadershipAppointments;
    private final AuthorityDelegationRepository delegations;

    public OrganisationalScopeService(
            UserAccountRepository users,
            AcademicUnitRepository academicUnits,
            StaffLeadershipAppointmentRepository leadershipAppointments,
            AuthorityDelegationRepository delegations) {
        this.users = users;
        this.academicUnits = academicUnits;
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
        for (StaffLeadershipAppointment appointment : activeLeadership) {
            if (appointment.getAcademicUnitId() == null) continue;
            if (appointment.getPosition() == StaffLeadershipPosition.DEAN_OF_FACULTY) {
                deanUnitIds.add(appointment.getAcademicUnitId());
            } else if (appointment.getPosition() == StaffLeadershipPosition.HEAD_OF_DEPARTMENT) {
                hodUnitIds.add(appointment.getAcademicUnitId());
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
            user.getId(), unrestricted, accessibleOptions, deanOptions, hodOptions, delegatedPermissions);
    }

    public void assertCanAccessUnit(UUID academicUnitId) {
        if (academicUnitId == null) return;
        GovernanceDtos.ScopeSummaryResponse scope = currentScope();
        if (scope.unrestricted()) return;
        boolean allowed = scope.accessibleUnits().stream().anyMatch(unit -> unit.id().equals(academicUnitId));
        if (!allowed) {
            throw new AccessDeniedException("Your leadership or delegation scope does not include this academic unit");
        }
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
            return java.util.Optional.empty();
        }
        try {
            GovernanceDtos.ScopeSummaryResponse scope = currentScope();
            if (scope.unrestricted()) {
                return java.util.Optional.empty();
            }
            Set<UUID> ids = new LinkedHashSet<>();
            scope.accessibleUnits().forEach(unit -> ids.add(unit.id()));
            return java.util.Optional.of(ids);
        } catch (RuntimeException ex) {
            return java.util.Optional.empty();
        }
    }

    private GovernanceDtos.UnitOption toUnitOption(AcademicUnit unit) {
        return new GovernanceDtos.UnitOption(
            unit.getId(), unit.getCode(), unit.getName(), unit.getType().name(), unit.getParentUnitId());
    }
}
