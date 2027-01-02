package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffDtos;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffStatusHistory;
import com.server.TIMS.identity.domain.RoleAssignmentApprovalStatus;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffRoleHistoryRepository;
import com.server.TIMS.identity.repository.RoleAssignmentApprovalRequestRepository;
import com.server.TIMS.identity.repository.StaffStatusHistoryRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.PersonIdentity;
import com.server.TIMS.student.repository.PersonIdentityRepository;
import com.server.TIMS.student.application.PersonIdentityLinkService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffService {
    private static final java.util.Set<String> PRIVILEGED_PERMISSIONS = java.util.Set.of(
        "user:write", "institution:write", "finance:approve", "procurement:approve",
        "scholarships:approve", "communications:approve", "documents:approve",
        "student:lifecycle:approve", "welfare:manage", "administration:read", "administration:manage", "audit:read");
    private static final Set<String> NON_STAFF_ROLES = Set.of("STUDENT", "PARENT_SPONSOR");
    private static final List<java.util.Set<String>> SEPARATION_OF_DUTIES = List.of(
        java.util.Set.of("finance:write", "finance:approve"),
        java.util.Set.of("procurement:manage", "procurement:approve"),
        java.util.Set.of("communications:write", "communications:approve"),
        java.util.Set.of("scholarships:write", "scholarships:approve"));
    private final UserAccountRepository users;
    private final StaffProfileRepository profiles;
    private final StaffStatusHistoryRepository history;
    private final StaffRoleHistoryRepository roleHistory;
    private final RoleRepository roles;
    private final RoleAssignmentApprovalRequestRepository approvalRequests;
    private final AcademicUnitRepository academicUnits;
    private final AccountSecurityService accountSecurity;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public StaffService(UserAccountRepository users, StaffProfileRepository profiles,
                        StaffStatusHistoryRepository history, StaffRoleHistoryRepository roleHistory,
                        RoleRepository roles, AcademicUnitRepository academicUnits,
                        RoleAssignmentApprovalRequestRepository approvalRequests,
                        AccountSecurityService accountSecurity,
                        PasswordEncoder passwordEncoder, AuditService audit) {
        this.users = users;
        this.profiles = profiles;
        this.history = history;
        this.roleHistory = roleHistory;
        this.roles = roles;
        this.academicUnits = academicUnits;
        this.approvalRequests = approvalRequests;
        this.accountSecurity = accountSecurity;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<StaffDtos.Response> search(String query, Pageable pageable) {
        return search(query, null, null, null, null, pageable);
    }

    private com.server.TIMS.governance.application.OrganisationalScopeService scopeService;
    private PersonIdentityRepository personIdentities;
    private PersonIdentityLinkService personIdentityLinks;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPersonIdentityRepository(PersonIdentityRepository personIdentities) {
        this.personIdentities = personIdentities;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPersonIdentityLinks(PersonIdentityLinkService personIdentityLinks) {
        this.personIdentityLinks = personIdentityLinks;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setScopeService(com.server.TIMS.governance.application.OrganisationalScopeService scopeService) {
        this.scopeService = scopeService;
    }

    @Transactional(readOnly = true)
    public Page<StaffDtos.Response> search(String query, UUID academicUnitId, String employmentType,
                                           StaffEmploymentStatus employmentStatus, String roleName,
                                           Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalized = normalizeFilter(query);
        String normalizedType = normalizeFilter(employmentType);
        String normalizedRole = normalizeFilter(roleName);
        if (scopeService != null) {
            var scopedUnits = scopeService.scopedUnitIdsIfRestricted();
            if (scopedUnits.isPresent()) {
                java.util.Set<UUID> allowedUnits = scopedUnits.get();
                if (academicUnitId != null) {
                    scopeService.assertCanAccessUnit(academicUnitId);
                }
                if (allowedUnits.isEmpty()) {
                    return Page.empty(pageable);
                }
                return users.searchStaffByInstitutionScoped(
                        institutionId, allowedUnits, normalized, academicUnitId, normalizedType, employmentStatus, normalizedRole, pageable)
                    .map(user -> toResponse(user, institutionId));
            }
        }
        return users.searchStaffByInstitution(
                institutionId, normalized, academicUnitId, normalizedType, employmentStatus, normalizedRole, pageable)
            .map(user -> toResponse(user, institutionId));
    }

    @Transactional(readOnly = true)
    public List<StaffDtos.AccessRoleOption> availableRoles() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return roles.findAllByInstitutionIdIsNullOrInstitutionId(institutionId).stream()
            .filter(role -> !NON_STAFF_ROLES.contains(role.getName()))
            .map(role -> new StaffDtos.AccessRoleOption(role.getName(), role.getDisplayName(), isPrivileged(role)))
            .sorted(Comparator.comparing(StaffDtos.AccessRoleOption::displayName,
                String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    public List<String> validateHiringRoles(List<String> roleNames, UUID institutionId) {
        Set<String> normalizedNames = normalizeRoleNames(roleNames);
        Set<Role> selectedRoles = resolveRoles(normalizedNames, institutionId);
        if (selectedRoles.stream().anyMatch(role -> NON_STAFF_ROLES.contains(role.getName()))) {
            throw new IllegalArgumentException("The selected role is not assignable to staff through hiring");
        }
        if (!currentActorCanAssignPrivilegedRoles() && selectedRoles.stream().anyMatch(this::isPrivileged)) {
            throw new IllegalArgumentException("Privileged roles can only be assigned by a Super Administrator or through Users & roles");
        }
        validateRoleSeparationOfDuties(selectedRoles);
        return normalizedNames.stream().sorted().toList();
    }

    @Transactional
    public void assignHiringRoles(UserAccount user, List<String> roleNames, UUID institutionId, UUID actorId) {
        List<String> previousRoles = user.getRoles().stream().map(Role::getName).sorted().toList();
        var mergedRoleNames = new java.util.LinkedHashSet<>(previousRoles);
        mergedRoleNames.addAll(roleNames);
        List<String> assignedRoles = replaceRoles(user, List.copyOf(mergedRoleNames), institutionId);
        users.save(user);
        if (!previousRoles.equals(assignedRoles)) {
            recordRoleHistory(user.getId(), previousRoles, assignedRoles,
                "Assigned from accepted employment offer", actorId, institutionId);
        }
    }

    @Transactional
    public StaffDtos.Response create(StaffDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("Email is already in use");
        if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(request.employeeNumber().trim(), institutionId).isPresent()) {
            throw new IllegalArgumentException("Employee number is already in use");
        }
        AcademicUnit primaryUnit = findPrimaryUnit(request.primaryAcademicUnitId(), institutionId);
        UserAccount user = new UserAccount(email, passwordEncoder.encode(UUID.randomUUID().toString()),
            request.firstName().trim(), request.lastName().trim(), institutionId);
        user.invite();
        user.assignInstitutionId(institutionId);
        List<String> assignedRoles = replaceRoles(user, request.roleNames(), institutionId);
        users.save(user);
        StaffProfile profile = new StaffProfile(user.getId(), request.employeeNumber().trim(),
            request.jobTitle().trim(), primaryUnit == null ? clean(request.department()) : primaryUnit.getName(),
            request.employmentType().trim(),
            request.startDate(), clean(request.phone()));
        profile.assignAcademicUnit(primaryUnit == null ? null : primaryUnit.getId(),
            primaryUnit == null ? clean(request.department()) : primaryUnit.getName());
        if (personIdentities != null) {
            PersonIdentity person = personIdentities.findFirstByInstitutionIdAndEmailIgnoreCaseOrderByCreatedAtAsc(
                institutionId, email).orElseGet(() -> {
                    PersonIdentity created = new PersonIdentity(request.firstName().trim(),
                        null, request.lastName().trim(), email);
                    created.assignInstitutionId(institutionId);
                    return personIdentities.save(created);
                });
            profile.linkPerson(person.getPersonId());
            if (personIdentityLinks != null) {
                personIdentityLinks.link(institutionId, person.getPersonId(),
                    null, null, user.getId(), null);
            }
        }
        profile.assignInstitutionId(institutionId);
        profiles.save(profile);
        recordHistory(profile, null, StaffEmploymentStatus.ACTIVE, "Staff account created", actorId, institutionId);
        recordRoleHistory(user.getId(), List.of(), assignedRoles, "Staff account created", actorId, institutionId);
        accountSecurity.resendStaffInvitation(user.getId(), actorId);
        audit.record(actorId, "CREATE", "STAFF_ACCOUNT", user.getId().toString(), "Staff account and profile created");
        return toResponse(user, institutionId);
    }

    @Transactional
    public StaffDtos.Response update(UUID accountId, StaffDtos.UpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        UserAccount user = users.findByIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        AcademicUnit primaryUnit = findPrimaryUnit(request.primaryAcademicUnitId(), institutionId);
        String resolvedDepartment = primaryUnit == null ? clean(request.department()) : primaryUnit.getName();
        StaffProfile profile = profiles.findByAccountIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseGet(() -> {
                String empNum = clean(request.employeeNumber());
                if (empNum == null) empNum = "STF-" + accountId.toString().substring(0, 6).toUpperCase();
                StaffProfile created = new StaffProfile(
                    accountId,
                    empNum,
                    request.jobTitle().trim(),
                    resolvedDepartment == null ? "General" : resolvedDepartment,
                    request.employmentType().trim(),
                    request.startDate() != null ? request.startDate() : java.time.LocalDate.now(),
                    clean(request.phone()));
                created.assignInstitutionId(institutionId);
                return profiles.save(created);
            });
        Map<String, Object> before = AuditService.snapshot(
            "firstName", user.getFirstName(),
            "lastName", user.getLastName(),
            "employeeNumber", profile.getEmployeeNumber(),
            "jobTitle", profile.getJobTitle(),
            "department", profile.getDepartment(),
            "employmentType", profile.getEmploymentType(),
            "startDate", profile.getStartDate(),
            "endDate", profile.getEndDate(),
            "phone", profile.getPhone(),
            "primaryAcademicUnitId", profile.getPrimaryAcademicUnitId(),
            "roles", user.getRoles().stream().map(Role::getName).sorted().toList());
        user.updateName(request.firstName(), request.lastName());
        String requestedEmpNum = clean(request.employeeNumber());
        if (requestedEmpNum != null && !requestedEmpNum.equalsIgnoreCase(profile.getEmployeeNumber())) {
            if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(requestedEmpNum, institutionId).isPresent()) {
                throw new IllegalArgumentException("Employee number is already in use");
            }
        }
        profile.updateIdentity(requestedEmpNum, request.startDate());
        profile.update(request.jobTitle().trim(), resolvedDepartment,
            request.employmentType().trim(), request.endDate() != null ? request.endDate() : profile.getEndDate(), clean(request.phone()));
        profile.assignAcademicUnit(primaryUnit == null ? null : primaryUnit.getId(), resolvedDepartment);
        if (request.roleNames() != null) {
            List<String> previousRoleNames = user.getRoles().stream().map(role -> role.getName()).sorted().toList();
            List<String> after = replaceRoles(user, request.roleNames(), institutionId);
            if (!previousRoleNames.equals(after)) {
                if (request.roleChangeReason() == null || request.roleChangeReason().isBlank()) {
                    throw new IllegalArgumentException("A reason is required when changing staff roles");
                }
                recordRoleHistory(accountId, previousRoleNames, after, request.roleChangeReason().trim(), actorId, institutionId);
            }
        }
        users.save(user);
        Map<String, Object> after = AuditService.snapshot(
            "firstName", user.getFirstName(),
            "lastName", user.getLastName(),
            "employeeNumber", profile.getEmployeeNumber(),
            "jobTitle", profile.getJobTitle(),
            "department", profile.getDepartment(),
            "employmentType", profile.getEmploymentType(),
            "startDate", profile.getStartDate(),
            "endDate", profile.getEndDate(),
            "phone", profile.getPhone(),
            "primaryAcademicUnitId", profile.getPrimaryAcademicUnitId(),
            "roles", user.getRoles().stream().map(Role::getName).sorted().toList());
        audit.recordChanges(actorId, "UPDATE", "STAFF_ACCOUNT", accountId.toString(),
            "Staff profile or roles updated", before, after);
        return toResponse(user, institutionId);
    }

    @Transactional
    public StaffDtos.Response changeStatus(UUID accountId, StaffDtos.AccountStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (actorId.equals(accountId)) throw new IllegalArgumentException("You cannot change your own staff account status");
        if (request.reason() == null || request.reason().isBlank()) {
            throw new IllegalArgumentException("A reason is required for staff status changes");
        }
        UserAccount user = users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        StaffProfile profile = profiles.findByAccountIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        StaffEmploymentStatus previous = profile.getEmploymentStatus();
        if (previous == request.status()) throw new IllegalArgumentException("Staff account already has the requested status");
        profile.changeEmploymentStatus(request.status(), request.endDate());
        if (request.status() == StaffEmploymentStatus.TERMINATED) {
            user.deactivate();
        } else if (request.status() == StaffEmploymentStatus.ACTIVE && !user.isActive()
            && user.isEmailVerified()) {
            user.reactivate(passwordEncoder.encode(UUID.randomUUID().toString()));
        }
        users.save(user);
        recordHistory(profile, previous, request.status(), request.reason().trim(), actorId, institutionId);
        audit.record(actorId, "STATUS_CHANGE", "STAFF_ACCOUNT", accountId.toString(),
            "Staff employment status changed from " + previous + " to " + request.status());
        return toResponse(user, institutionId);
    }

    @Transactional(readOnly = true)
    public List<StaffDtos.HistoryResponse> statusHistory(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        return history.findAllByInstitutionIdAndAccountIdOrderByChangedAtDesc(institutionId, accountId)
            .stream().map(row -> new StaffDtos.HistoryResponse(row.getId(), row.getPreviousStatus(),
                row.getNewStatus(), row.getReason(), row.getActorUserId(), row.getChangedAt())).toList();
    }

    @Transactional(readOnly = true)
    public StaffDtos.Response profile(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        return toResponse(user, institutionId);
    }

    @Transactional(readOnly = true)
    public String exportCsv() {
        return exportCsv(null, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public String exportCsv(String query, UUID academicUnitId, String employmentType,
                            StaffEmploymentStatus employmentStatus, String roleName) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalizedQuery = normalizeFilter(query);
        String normalizedType = normalizeFilter(employmentType);
        String normalizedRole = normalizeFilter(roleName);
        List<StaffProfile> staffProfiles = profiles.findAllByInstitutionIdOrderByEmployeeNumberAsc(institutionId);
        Map<UUID, UserAccount> accounts = users.findAllByInstitutionIdAndIdIn(institutionId,
            staffProfiles.stream().map(StaffProfile::getAccountId).toList()).stream()
            .collect(java.util.stream.Collectors.toMap(UserAccount::getId, user -> user));
        Map<UUID, String> unitCodes = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId).stream()
            .collect(java.util.stream.Collectors.toMap(AcademicUnit::getId, AcademicUnit::getCode));
        StringBuilder csv = new StringBuilder(
            "employeeNumber,firstName,lastName,email,jobTitle,employmentType,startDate,roleNames,phone,academicUnitCode,department,endDate,employmentStatus\n");
        for (StaffProfile profile : staffProfiles) {
            UserAccount user = accounts.get(profile.getAccountId());
            if (user == null) throw new IllegalStateException("Staff profile references a missing account");
            if (academicUnitId != null && !academicUnitId.equals(profile.getPrimaryAcademicUnitId())) continue;
            if (normalizedType != null && !normalizedType.equalsIgnoreCase(profile.getEmploymentType())) continue;
            if (employmentStatus != null && employmentStatus != profile.getEmploymentStatus()) continue;
            if (normalizedRole != null && user.getRoles().stream().noneMatch(r -> r.getName().equals(normalizedRole))) {
                continue;
            }
            if (normalizedQuery != null && !matchesStaffQuery(user, profile, normalizedQuery)) continue;
            List<String> values = List.of(profile.getEmployeeNumber(), user.getFirstName(), user.getLastName(),
                user.getEmail(), profile.getJobTitle(), profile.getEmploymentType(), profile.getStartDate().toString(),
                user.getRoles().stream().map(Role::getName).sorted()
                    .collect(java.util.stream.Collectors.joining("|")), csvValue(profile.getPhone()),
                unitCodes.getOrDefault(profile.getPrimaryAcademicUnitId(), ""),
                csvValue(profile.getDepartment()),
                profile.getEndDate() == null ? "" : profile.getEndDate().toString(),
                profile.getEmploymentStatus().name());
            csv.append(values.stream().map(this::csvCell).collect(java.util.stream.Collectors.joining(",")))
                .append('\n');
        }
        return csv.toString();
    }

    private String normalizeFilter(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private boolean matchesStaffQuery(UserAccount user, StaffProfile profile, String query) {
        String lower = query.toLowerCase(java.util.Locale.ROOT);
        return (user.getEmail() != null && user.getEmail().toLowerCase(java.util.Locale.ROOT).contains(lower))
            || (user.getFirstName() != null && user.getFirstName().toLowerCase(java.util.Locale.ROOT).contains(lower))
            || (user.getLastName() != null && user.getLastName().toLowerCase(java.util.Locale.ROOT).contains(lower))
            || (profile.getEmployeeNumber() != null && profile.getEmployeeNumber().toLowerCase(java.util.Locale.ROOT).contains(lower))
            || (profile.getJobTitle() != null && profile.getJobTitle().toLowerCase(java.util.Locale.ROOT).contains(lower));
    }

    public void resendInvitation(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        accountSecurity.resendStaffInvitation(accountId, actorId);
    }

    private List<String> replaceRoles(UserAccount user, List<String> roleNames, UUID institutionId) {
        Set<String> selected = normalizeRoleNames(roleNames);
        var existingRoles = new HashSet<>(user.getRoles());
        List<String> currentRoleNames = existingRoles.stream().map(Role::getName).sorted().toList();
        if (user.getId() != null && !currentRoleNames.equals(selected.stream().sorted().toList())
            && approvalRequests.existsByInstitutionIdAndAccountIdAndStatus(
                institutionId, user.getId(), RoleAssignmentApprovalStatus.PENDING)) {
            throw new IllegalArgumentException(
                "This account has a pending privileged role request; resolve it before changing roles");
        }
        boolean canManagePrivileged = currentActorCanAssignPrivilegedRoles();
        if (!canManagePrivileged && existingRoles.stream().anyMatch(role -> isPrivileged(role) && !selected.contains(role.getName()))) {
            throw new IllegalArgumentException(
                "Privileged role revocations must be reviewed through Users & roles");
        }
        Set<Role> selectedRoles = resolveRoles(selected, institutionId);
        for (Role role : selectedRoles) {
            if (NON_STAFF_ROLES.contains(role.getName()) && !existingRoles.contains(role)) {
                throw new IllegalArgumentException("Role is not assignable to a staff account: " + role.getName());
            }
            if (!canManagePrivileged && isPrivileged(role) && !existingRoles.contains(role)) {
                throw new IllegalArgumentException(
                    "Request privileged role assignments through Users & roles for independent approval");
            }
        }
        validateRoleSeparationOfDuties(selectedRoles);
        user.getRoles().clear();
        user.getRoles().addAll(selectedRoles);
        return selected.stream().sorted().toList();
    }

    private Set<String> normalizeRoleNames(List<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            throw new IllegalArgumentException("At least one staff access role is required");
        }
        Set<String> normalized = new java.util.LinkedHashSet<>();
        for (String roleName : roleNames) {
            if (roleName == null || roleName.isBlank()) throw new IllegalArgumentException("Role name is required");
            normalized.add(roleName.trim().toUpperCase(java.util.Locale.ROOT).replace(' ', '_'));
        }
        if (normalized.size() != roleNames.size()) throw new IllegalArgumentException("Role names must be unique");
        return normalized;
    }

    private Set<Role> resolveRoles(Set<String> roleNames, UUID institutionId) {
        Set<Role> resolved = new HashSet<>();
        for (String roleName : roleNames) {
            Role role = roles.findById(roleName)
                .filter(candidate -> candidate.getInstitutionId() == null
                    || candidate.getInstitutionId().equals(institutionId))
                .orElseThrow(() -> new IllegalArgumentException(
                    "Role not available for this institution: " + roleName));
            resolved.add(role);
        }
        return resolved;
    }

    private boolean currentActorCanAssignPrivilegedRoles() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        var authorities = auth.getAuthorities().stream()
            .map(a -> a.getAuthority())
            .collect(java.util.stream.Collectors.toSet());
        return authorities.contains("ROLE_SUPER_ADMINISTRATOR")
            || (authorities.contains("user:write") && authorities.contains("administration:manage"));
    }

    private boolean isPrivileged(Role role) {
        return "SUPER_ADMINISTRATOR".equals(role.getName())
            || role.getPermissions().stream().map(permission -> permission.getCode())
                .anyMatch(PRIVILEGED_PERMISSIONS::contains);
    }

    private boolean isAssignableToStaff(Role role) {
        return !isPrivileged(role) && !NON_STAFF_ROLES.contains(role.getName());
    }

    private void validateRoleSeparationOfDuties(Set<Role> selectedRoles) {
        if (selectedRoles.stream().anyMatch(role -> role.getName().equals("SUPER_ADMINISTRATOR"))) return;
        java.util.Set<String> permissionCodes = selectedRoles.stream()
            .flatMap(role -> role.getPermissions().stream()).map(permission -> permission.getCode())
            .collect(java.util.stream.Collectors.toSet());
        for (java.util.Set<String> conflict : SEPARATION_OF_DUTIES) {
            if (permissionCodes.containsAll(conflict)) {
                throw new IllegalArgumentException("Role assignment violates separation of duties: "
                    + String.join(" and ", conflict.stream().sorted().toList()));
            }
        }
    }

    private StaffDtos.Response toResponse(UserAccount user, UUID institutionId) {
        StaffProfile profile = profiles.findByAccountIdAndInstitutionId(user.getId(), institutionId)
            .orElse(null);
        List<String> roleNames = user.getRoles().stream().map(role -> role.getName()).sorted().toList();
        if (profile == null) {
            String primaryRoleTitle = user.getRoles().stream()
                .map(Role::getDisplayName)
                .sorted()
                .findFirst()
                .orElse("Staff member");
            return new StaffDtos.Response(user.getId(), "PENDING", user.getEmail(),
                user.getFirstName(), user.getLastName(), primaryRoleTitle, "Unassigned",
                "FULL_TIME", StaffEmploymentStatus.ACTIVE, java.time.LocalDate.now(),
                null, null, user.isActive(), user.isEmailVerified(),
                user.isActive() ? "ACTIVE" : user.isEmailVerified() ? "DEACTIVATED" : "INVITATION_PENDING",
                null, null, roleNames);
        }
        String unitName = profile.getPrimaryAcademicUnitId() == null ? null
            : academicUnits.findByIdAndInstitutionId(profile.getPrimaryAcademicUnitId(), institutionId)
                .map(AcademicUnit::getName).orElse(null);
        return new StaffDtos.Response(user.getId(), profile.getEmployeeNumber(), user.getEmail(),
            user.getFirstName(), user.getLastName(), profile.getJobTitle(), profile.getDepartment(),
            profile.getEmploymentType(), profile.getEmploymentStatus(), profile.getStartDate(),
            profile.getEndDate(), profile.getPhone(), user.isActive(), user.isEmailVerified(),
            user.isActive() ? "ACTIVE" : user.isEmailVerified() ? "DEACTIVATED" : "INVITATION_PENDING",
            profile.getPrimaryAcademicUnitId(), unitName,
            roleNames);
    }

    private AcademicUnit findPrimaryUnit(UUID unitId, UUID institutionId) {
        if (unitId == null) return null;
        return academicUnits.findByIdAndInstitutionId(unitId, institutionId)
            .filter(AcademicUnit::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Primary academic unit is unavailable"));
    }

    private void recordRoleHistory(UUID accountId, List<String> previous, List<String> next,
                                  String reason, UUID actorId, UUID institutionId) {
        var event = new com.server.TIMS.identity.domain.StaffRoleHistory(accountId,
            String.join(",", previous), String.join(",", next), reason, actorId);
        event.assignInstitutionId(institutionId);
        roleHistory.save(event);
    }

    private void recordHistory(StaffProfile profile, StaffEmploymentStatus previous,
                               StaffEmploymentStatus next, String reason, UUID actorId, UUID institutionId) {
        StaffStatusHistory row = new StaffStatusHistory(profile.getAccountId(), previous, next, reason, actorId);
        row.assignInstitutionId(institutionId);
        history.save(row);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (safe.matches("^\\s*[=+\\-@].*")) safe = "'" + safe;
        String escaped = safe.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    private String csvValue(String value) {
        return value == null ? "" : value;
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
