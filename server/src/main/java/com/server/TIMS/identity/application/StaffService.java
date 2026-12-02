package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffDtos;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffStatusHistory;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffStatusHistoryRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class StaffService {
    private final UserAccountRepository users;
    private final StaffProfileRepository profiles;
    private final StaffStatusHistoryRepository history;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public StaffService(UserAccountRepository users, StaffProfileRepository profiles,
                        StaffStatusHistoryRepository history, RoleRepository roles,
                        PasswordEncoder passwordEncoder, AuditService audit) {
        this.users = users;
        this.profiles = profiles;
        this.history = history;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<StaffDtos.Response> search(String query, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalized = query == null || query.isBlank() ? null : query.trim();
        return users.searchByInstitution(institutionId, normalized, pageable)
            .map(user -> toResponse(user, institutionId));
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
        UserAccount user = new UserAccount(email, passwordEncoder.encode(UUID.randomUUID().toString()),
            request.firstName().trim(), request.lastName().trim(), institutionId);
        user.invite();
        user.assignInstitutionId(institutionId);
        replaceRoles(user, request.roleNames());
        users.save(user);
        StaffProfile profile = new StaffProfile(user.getId(), request.employeeNumber().trim(),
            request.jobTitle().trim(), clean(request.department()), request.employmentType().trim(),
            request.startDate(), clean(request.phone()));
        profile.assignInstitutionId(institutionId);
        profiles.save(profile);
        recordHistory(profile, null, StaffEmploymentStatus.ACTIVE, "Staff account created", actorId, institutionId);
        audit.record(actorId, "CREATE", "STAFF_ACCOUNT", user.getId().toString(), "Staff account and profile created");
        return toResponse(user, institutionId);
    }

    @Transactional
    public StaffDtos.Response update(UUID accountId, StaffDtos.UpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        UserAccount user = users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        StaffProfile profile = profiles.findByAccountIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        profile.update(request.jobTitle().trim(), clean(request.department()),
            request.employmentType().trim(), profile.getEndDate(), clean(request.phone()));
        replaceRoles(user, request.roleNames());
        users.save(user);
        audit.record(actorId, "UPDATE", "STAFF_ACCOUNT", accountId.toString(), "Staff profile or roles updated");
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
        } else if (request.status() == StaffEmploymentStatus.ACTIVE && !user.isActive()) {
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

    private void replaceRoles(UserAccount user, List<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) throw new IllegalArgumentException("At least one role is required");
        var selected = new HashSet<>(roleNames);
        if (selected.size() != roleNames.size()) throw new IllegalArgumentException("Role names must be unique");
        user.getRoles().clear();
        for (String roleName : selected) {
            if (roleName == null || roleName.isBlank()) throw new IllegalArgumentException("Role name is required");
            String normalized = roleName.trim();
            var role = roles.findById(normalized);
            if (role.isEmpty()) role = roles.findById(normalized.toUpperCase().replace(' ', '_'));
            if (role.isEmpty()) throw new IllegalArgumentException("Role not found: " + roleName);
            user.getRoles().add(role.get());
        }
    }

    private StaffDtos.Response toResponse(UserAccount user, UUID institutionId) {
        StaffProfile profile = profiles.findByAccountIdAndInstitutionId(user.getId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Staff account has no staff profile"));
        return new StaffDtos.Response(user.getId(), profile.getEmployeeNumber(), user.getEmail(),
            user.getFirstName(), user.getLastName(), profile.getJobTitle(), profile.getDepartment(),
            profile.getEmploymentType(), profile.getEmploymentStatus(), profile.getStartDate(),
            profile.getEndDate(), profile.getPhone(), user.isActive(),
            user.getRoles().stream().map(role -> role.getName()).sorted().toList());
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

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
