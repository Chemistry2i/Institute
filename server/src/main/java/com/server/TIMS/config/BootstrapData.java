package com.server.TIMS.config;

import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Configuration
public class BootstrapData {
    @Bean
    CommandLineRunner seedIdentity(RoleRepository roles, PermissionRepository permissions,
                                   UserAccountRepository users, PasswordEncoder passwordEncoder,
                                   @Value("${app.bootstrap.admin-email:}") String adminEmail,
                                   @Value("${app.bootstrap.admin-password:}") String adminPassword) {
        return args -> seed(roles, permissions, users, passwordEncoder, adminEmail, adminPassword);
    }

    @Transactional
    void seed(RoleRepository roles, PermissionRepository permissions, UserAccountRepository users,
              PasswordEncoder passwordEncoder, String adminEmail, String adminPassword) {
        Map<String, String> permissionDefinitions = Map.ofEntries(
            Map.entry("institution:read", "Read institution configuration"),
            Map.entry("institution:write", "Manage institution configuration"),
            Map.entry("user:read", "Read user accounts"),
            Map.entry("user:write", "Manage user accounts"),
            Map.entry("student:read", "Read student records"),
            Map.entry("student:write", "Manage student records"),
            Map.entry("academic:read", "Read academic structure"),
            Map.entry("academic:write", "Manage academic structure"),
            Map.entry("registration:read", "Read course registrations"),
            Map.entry("registration:write", "Manage course registrations"),
            Map.entry("operations:read", "Read operational module records"),
            Map.entry("operations:write", "Manage operational module records"),
            Map.entry("reports:read", "Read institutional reports"),
            Map.entry("admissions:read", "Read admissions applications"),
            Map.entry("admissions:review", "Review and screen admissions applications"),
            Map.entry("admissions:documents:verify", "Verify admissions documents"),
            Map.entry("admissions:offer", "Issue and manage admission offers"),
            Map.entry("admissions:matriculate", "Clear and matriculate accepted applicants"),
            Map.entry("admissions:intake:manage", "Manage admissions intakes"),
            Map.entry("admissions:report", "Read admissions reports")
        );
        permissionDefinitions.forEach((code, description) -> permissions.findById(code).orElseGet(() -> permissions.save(new Permission(code, description))));

        Role administrator = roles.findById("SUPER_ADMINISTRATOR").orElseGet(() -> roles.save(new Role("SUPER_ADMINISTRATOR", "Full system administration")));
        administrator.getPermissions().addAll(permissions.findAll());
        roles.save(administrator);

        Role admissionsOfficer = roles.findById("ADMISSIONS_OFFICER")
            .orElseGet(() -> roles.save(new Role("ADMISSIONS_OFFICER", "Admissions processing and review")));
        admissionsOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "admissions:read", "admissions:review", "admissions:documents:verify",
            "admissions:offer", "admissions:matriculate", "admissions:report"
        )));
        roles.save(admissionsOfficer);

        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            if (!users.existsByRoles_Name("SUPER_ADMINISTRATOR")) {
                throw new IllegalStateException("No Super Administrator exists. Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD before starting the backend.");
            }
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to provision the Super Administrator");
        }
        if (!adminEmail.isBlank()) {
            UserAccount admin = users.findByEmailIgnoreCase(adminEmail.trim())
                .orElseGet(() -> new UserAccount(adminEmail.trim().toLowerCase(),
                    passwordEncoder.encode(adminPassword), "System", "Administrator", null));
            admin.getRoles().add(administrator);
            users.save(admin);
        }
    }
}
