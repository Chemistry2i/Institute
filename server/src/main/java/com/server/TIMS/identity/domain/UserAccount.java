package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "user_accounts")
public class UserAccount extends BaseEntity {
    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "institution_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private java.util.UUID institutionId;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = true;

    @Column(name = "mfa_email_enabled", nullable = false)
    private boolean mfaEmailEnabled;

    @Column(name = "mfa_totp_enabled", nullable = false)
    private boolean mfaTotpEnabled;

    @Column(name = "totp_secret", length = 64)
    private String totpSecret;

    @Column(name = "preferred_theme_mode", length = 5)
    private String preferredThemeMode;

    @Column(name = "password_changed_at")
    private java.time.Instant passwordChangedAt = java.time.Instant.now();

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private java.time.Instant lockedUntil;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
        joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_name"))
    private Set<Role> roles = new HashSet<>();

    protected UserAccount() {
    }

    public UserAccount(String email, String passwordHash, String firstName, String lastName, java.util.UUID institutionId) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.firstName = firstName;
        this.lastName = lastName;
        this.institutionId = institutionId;
    }

    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public java.util.UUID getInstitutionId() { return institutionId; }
    public boolean isActive() { return active; }
    public boolean isEmailVerified() { return emailVerified; }
    public boolean isMfaEmailEnabled() { return mfaEmailEnabled; }
    public boolean isMfaTotpEnabled() { return mfaTotpEnabled; }
    public String getTotpSecret() { return totpSecret; }
    public String getPreferredThemeMode() { return preferredThemeMode; }
    public java.time.Instant getPasswordChangedAt() { return passwordChangedAt; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public java.time.Instant getLockedUntil() { return lockedUntil; }
    public Set<Role> getRoles() { return roles; }

    public void assignInstitutionId(java.util.UUID institutionId) {
        java.util.Objects.requireNonNull(institutionId, "institutionId");
        if (this.institutionId != null && !this.institutionId.equals(institutionId)) {
            throw new IllegalStateException("A user account cannot be reassigned to another institution");
        }
        this.institutionId = institutionId;
    }

    public boolean isMfaEnabled() {
        return mfaEmailEnabled || mfaTotpEnabled;
    }

    public void invite() {
        this.active = false;
        this.emailVerified = false;
    }

    public void activate(String encodedPassword) {
        this.passwordHash = encodedPassword;
        this.active = true;
        this.emailVerified = true;
        this.passwordChangedAt = java.time.Instant.now();
        this.mustChangePassword = false;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void deactivate() {
        this.active = false;
    }

    public void reactivate(String encodedPassword) {
        this.passwordHash = encodedPassword;
        this.active = true;
        this.emailVerified = true;
        this.passwordChangedAt = java.time.Instant.now();
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void changePassword(String encodedPassword) {
        this.passwordHash = encodedPassword;
        this.passwordChangedAt = java.time.Instant.now();
        this.mustChangePassword = false;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void requirePasswordChange() {
        this.mustChangePassword = true;
    }

    public boolean isLocked(java.time.Instant now) {
        return this.lockedUntil != null && this.lockedUntil.isAfter(now);
    }

    public void recordFailedLogin(java.time.Instant now, int maxAttempts, java.time.Duration lockoutDuration) {
        this.failedLoginAttempts += 1;
        if (this.failedLoginAttempts >= Math.max(1, maxAttempts)) {
            this.lockedUntil = now.plus(lockoutDuration);
            this.failedLoginAttempts = 0;
        }
    }

    public void clearFailedLogins() {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void setMfaEmailEnabled(boolean enabled) {
        this.mfaEmailEnabled = enabled;
    }

    public void setPreferredThemeMode(String mode) {
        if (mode == null) {
            this.preferredThemeMode = null;
            return;
        }
        if (!mode.equalsIgnoreCase("light") && !mode.equalsIgnoreCase("dark")) {
            throw new IllegalArgumentException("Theme mode must be light or dark");
        }
        this.preferredThemeMode = mode.toLowerCase(java.util.Locale.ROOT);
    }

    public void setTotpSecret(String secret) {
        this.totpSecret = secret;
    }

    public void setMfaTotpEnabled(boolean enabled) {
        this.mfaTotpEnabled = enabled;
        if (!enabled) this.totpSecret = null;
    }

    public void updateName(String firstName, String lastName) {
        if (firstName != null && !firstName.isBlank()) this.firstName = firstName.trim();
        if (lastName != null && !lastName.isBlank()) this.lastName = lastName.trim();
    }
}
