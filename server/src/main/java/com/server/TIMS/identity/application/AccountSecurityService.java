package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.AuthDtos;
import com.server.TIMS.identity.domain.AuthActionPurpose;
import com.server.TIMS.identity.domain.AuthActionToken;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.AuthActionTokenRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.MfaRecoveryCodeRepository;
import com.server.TIMS.identity.domain.MfaRecoveryCode;
import com.server.TIMS.notifications.application.BrandedEmailTemplateRenderer;
import com.server.TIMS.security.TenantContext;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class AccountSecurityService {
    private static final java.util.Set<String> PRIVILEGED_PERMISSIONS = java.util.Set.of(
        "user:write", "institution:write", "finance:approve", "procurement:approve",
        "scholarships:approve", "communications:approve", "documents:approve",
        "student:lifecycle:approve", "welfare:manage", "administration:read", "administration:manage", "audit:read");

    private static final Logger LOGGER = LoggerFactory.getLogger(AccountSecurityService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String RESET_MESSAGE = "If an active account matches that email, password reset instructions will be sent.";

    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final AuthActionTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final AuditService auditService;
    private final MfaRecoveryCodeRepository recoveryCodes;
    private final String frontendBaseUrl;
    private final String mailFrom;
    private BrandedEmailTemplateRenderer templateRenderer;
    private StaffProfileRepository staffProfiles;

    public AccountSecurityService(UserAccountRepository users, RoleRepository roles, AuthActionTokenRepository tokens,
                                  PasswordEncoder passwordEncoder, ObjectProvider<JavaMailSender> mailSender, AuditService auditService,
                                  MfaRecoveryCodeRepository recoveryCodes,
                                  @Value("${app.auth.frontend-base-url:http://localhost:3000}") String frontendBaseUrl,
                                  @Value("${app.mail.from:no-reply@tims.local}") String mailFrom) {
        this.users = users;
        this.roles = roles;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.auditService = auditService;
        this.recoveryCodes = recoveryCodes;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
        this.mailFrom = mailFrom;
    }

    @Autowired(required = false)
    public void setTemplateRenderer(BrandedEmailTemplateRenderer templateRenderer) {
        this.templateRenderer = templateRenderer;
    }

    @Autowired(required = false)
    public void setStaffProfiles(StaffProfileRepository staffProfiles) {
        this.staffProfiles = staffProfiles;
    }

    private String nextDefaultEmployeeNumber(UUID institutionId) {
        int sequence = 1;
        while (staffProfiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(
            String.format("STF%03d", sequence), institutionId).isPresent()) {
            sequence++;
        }
        return String.format("STF%03d", sequence);
    }

    @Transactional
    public void invite(AuthDtos.InviteRequest request, String actorEmail) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("An account already exists for that email address");
        }
        Role role = roles.findById(request.roleName())
            .filter(candidate -> candidate.getInstitutionId() == null
                || candidate.getInstitutionId().equals(institutionId))
            .orElseThrow(() -> new IllegalArgumentException("The selected role does not exist"));
        boolean privilegedRole = "SUPER_ADMINISTRATOR".equals(role.getName())
            || role.getPermissions().stream().map(permission -> permission.getCode()).anyMatch(
                PRIVILEGED_PERMISSIONS::contains);
        if (privilegedRole) {
            throw new IllegalArgumentException(
                "Invite the account without privileged access, then request the role through Users & roles for independent approval");
        }
        UserAccount user = new UserAccount(email, passwordEncoder.encode(createOpaqueToken()),
            request.firstName().trim(), request.lastName().trim(), institutionId);
        user.invite();
        user.getRoles().add(role);
        users.save(user);
        if (staffProfiles != null && !java.util.Set.of("STUDENT", "PARENT_SPONSOR").contains(role.getName())) {
            StaffProfile profile = new StaffProfile(
                user.getId(),
                nextDefaultEmployeeNumber(institutionId),
                role.getDisplayName(),
                "General",
                "FULL_TIME",
                java.time.LocalDate.now(),
                null);
            profile.assignInstitutionId(institutionId);
            staffProfiles.save(profile);
        }
        String activationToken = issueToken(user, AuthActionPurpose.ACCOUNT_ACTIVATION, Duration.ofHours(24));
        send(user.getEmail(), "Activate your TIMS account",
            "Hello " + user.getFirstName() + ",\n\nActivate your TIMS account by setting a password using this link:\n"
                + frontendBaseUrl + "/activate?token=" + activationToken
                + "\n\nThis link expires in 24 hours. If you did not expect this invitation, contact your institution administrator.");
        auditService.record(actorId(actorEmail), "ACCOUNT_INVITE", "USER_ACCOUNT", user.getId().toString(), "Account invitation sent");
    }

    @Transactional
    public void resendStaffInvitation(UUID accountId, UUID actorId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        if (user.isActive() || user.isEmailVerified()) {
            throw new IllegalArgumentException("Only accounts awaiting activation can receive a new invitation");
        }
        String activationToken = issueToken(user, AuthActionPurpose.ACCOUNT_ACTIVATION, Duration.ofHours(24));
        send(user.getEmail(), "Activate your TIMS account",
            "Hello " + user.getFirstName() + ",\n\nActivate your TIMS account by setting a password using this link:\n"
                + frontendBaseUrl + "/activate?token=" + activationToken
                + "\n\nThis link expires in 24 hours. If you did not expect this invitation, contact your institution administrator.");
        auditService.record(actorId, "ACCOUNT_INVITE_RESENT", "USER_ACCOUNT", user.getId().toString(),
            "Staff activation invitation resent");
    }

    @Transactional
    public void activateAccount(AuthDtos.ActivationRequest request) {
        validatePassword(request.password());
        AuthActionToken token = usableToken(request.token(), AuthActionPurpose.ACCOUNT_ACTIVATION);
        token.consume(Instant.now());
        token.getUser().activate(passwordEncoder.encode(request.password()));
        auditService.record(token.getUser().getId(), "ACCOUNT_ACTIVATE", "USER_ACCOUNT",
            token.getUser().getId().toString(), "Invited account activated");
    }

    @Transactional
    public String requestPasswordReset(String email) {
        users.findByEmailIgnoreCase(email.trim())
            .filter(UserAccount::isActive)
            .ifPresent(user -> {
                String rawToken = issueToken(user, AuthActionPurpose.PASSWORD_RESET, Duration.ofMinutes(60));
                try {
                    send(user.getEmail(), "Reset your TIMS password",
                        "A password reset was requested for your TIMS account. Set a new password using this link:\n"
                            + frontendBaseUrl + "/reset-password?token=" + rawToken
                            + "\n\nThis link expires in 60 minutes. If you did not request this, you can ignore this message.");
                } catch (IllegalStateException exception) {
                    LOGGER.error("Unable to deliver password reset email", exception);
                }
            });
        return RESET_MESSAGE;
    }

    @Transactional
    public void resetPassword(AuthDtos.PasswordResetRequest request) {
        validatePassword(request.password());
        AuthActionToken token = usableToken(request.token(), AuthActionPurpose.PASSWORD_RESET);
        token.consume(Instant.now());
        token.getUser().changePassword(passwordEncoder.encode(request.password()));
        auditService.record(token.getUser().getId(), "PASSWORD_RESET", "USER_ACCOUNT",
            token.getUser().getId().toString(), "Password reset completed");
    }

    @Transactional
    public String createLoginMfaChallenge(UserAccount user) {
        return issueToken(user, AuthActionPurpose.MFA_CHALLENGE, Duration.ofMinutes(5));
    }

    @Transactional
    public void sendLoginEmailCode(String challengeToken) {
        AuthActionToken challenge = usableToken(challengeToken, AuthActionPurpose.MFA_CHALLENGE);
        requireCurrentInstitution(challenge.getUser());
        if (!challenge.getUser().isMfaEmailEnabled()) {
            throw new IllegalArgumentException("Email verification is not enabled for this account");
        }
        String code = createEmailCode();
        challenge.setCodeHash(hash(code));
        send(challenge.getUser().getEmail(), "Your TIMS sign-in code",
            "Your TIMS sign-in code is " + code + ". It expires in five minutes. Do not share this code with anyone.");
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public UserAccount completeLoginMfa(String challengeToken, String method, String code) {
        AuthActionToken challenge = usableToken(challengeToken, AuthActionPurpose.MFA_CHALLENGE);
        UserAccount user = challenge.getUser();
        requireCurrentInstitution(user);
        boolean valid = switch (method.toUpperCase(Locale.ROOT)) {
            case "EMAIL" -> user.isMfaEmailEnabled() && challenge.getCodeHash() != null
                && matchesHash(code, challenge.getCodeHash());
            case "TOTP" -> user.isMfaTotpEnabled() && verifyTotp(user.getTotpSecret(), code, Instant.now());
            case "RECOVERY" -> user.isMfaEnabled() && consumeRecoveryCode(user, code);
            default -> false;
        };
        if (!valid) {
            challenge.recordFailedAttempt();
            throw new IllegalArgumentException("The verification code is invalid or has expired");
        }
        challenge.consume(Instant.now());
        return user;
    }

    @Transactional(readOnly = true)
    public AuthDtos.MfaStatusResponse mfaStatus(String email) {
        UserAccount user = userByEmail(email);
        return new AuthDtos.MfaStatusResponse(user.isEmailVerified(), user.isMfaEmailEnabled(), user.isMfaTotpEnabled());
    }

    @Transactional
    public AuthDtos.TotpSetupResponse beginTotpSetup(String email) {
        UserAccount user = userByEmail(email);
        if (!user.isEmailVerified()) throw new IllegalArgumentException("Verify your email before enabling MFA");
        String secret = createTotpSecret();
        user.setTotpSecret(secret);
        String label = URLEncoder.encode("TIMS:" + user.getEmail(), StandardCharsets.UTF_8);
        String issuer = URLEncoder.encode("TIMS", StandardCharsets.UTF_8);
        String uri = "otpauth://totp/" + label + "?secret=" + secret + "&issuer=" + issuer + "&algorithm=SHA1&digits=6&period=30";
        return new AuthDtos.TotpSetupResponse(secret, uri);
    }

    @Transactional
    public void confirmTotpSetup(String email, String code) {
        UserAccount user = userByEmail(email);
        if (user.getTotpSecret() == null || !verifyTotp(user.getTotpSecret(), code, Instant.now())) {
            throw new IllegalArgumentException("The authenticator code is invalid");
        }
        user.setMfaTotpEnabled(true);
        auditService.record(user.getId(), "MFA_TOTP_ENABLE", "USER_ACCOUNT", user.getId().toString(), "Authenticator app enabled");
    }

    @Transactional
    public void disableTotp(String email) {
        UserAccount user = userByEmail(email);
        user.setMfaTotpEnabled(false);
        auditService.record(user.getId(), "MFA_TOTP_DISABLE", "USER_ACCOUNT", user.getId().toString(), "Authenticator app disabled");
    }

    @Transactional
    public java.util.List<String> regenerateRecoveryCodes(String email) {
        UserAccount user = userByEmail(email);
        if (!user.isMfaTotpEnabled()) {
            throw new IllegalArgumentException("Enable authenticator-app MFA before generating recovery codes");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        recoveryCodes.deleteAllByInstitutionIdAndUserId(institutionId, user.getId());
        java.util.List<String> rawCodes = new java.util.ArrayList<>();
        for (int index = 0; index < 10; index++) {
            String code = UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase(Locale.ROOT);
            MfaRecoveryCode recoveryCode = new MfaRecoveryCode(user.getId(), hash(code));
            recoveryCode.assignInstitutionId(institutionId);
            recoveryCodes.save(recoveryCode);
            rawCodes.add(code);
        }
        auditService.record(user.getId(), "MFA_RECOVERY_CODES_GENERATED", "USER_ACCOUNT",
            user.getId().toString(), "Authenticator recovery codes regenerated");
        return java.util.List.copyOf(rawCodes);
    }

    private boolean consumeRecoveryCode(UserAccount user, String code) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (code == null) return false;
        var stored = recoveryCodes.findByInstitutionIdAndUserIdAndCodeHashAndUsedAtIsNull(
            institutionId, user.getId(), hash(code.trim().toUpperCase(Locale.ROOT)));
        if (stored.isEmpty()) return false;
        stored.get().consume();
        return true;
    }

    @Transactional
    public String beginEmailMfaSetup(String email) {
        UserAccount user = userByEmail(email);
        if (!user.isEmailVerified()) throw new IllegalArgumentException("Verify your email before enabling email MFA");
        String challengeToken = issueToken(user, AuthActionPurpose.MFA_EMAIL_ENROLLMENT, Duration.ofMinutes(10));
        AuthActionToken token = usableToken(challengeToken, AuthActionPurpose.MFA_EMAIL_ENROLLMENT);
        String code = createEmailCode();
        token.setCodeHash(hash(code));
        send(user.getEmail(), "Enable TIMS email verification",
            "Your TIMS email verification code is " + code + ". It expires in ten minutes.");
        return challengeToken;
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void confirmEmailMfaSetup(String challengeToken, String code) {
        AuthActionToken token = usableToken(challengeToken, AuthActionPurpose.MFA_EMAIL_ENROLLMENT);
        if (token.getCodeHash() == null || !matchesHash(code, token.getCodeHash())) {
            token.recordFailedAttempt();
            throw new IllegalArgumentException("The verification code is invalid or has expired");
        }
        token.consume(Instant.now());
        token.getUser().setMfaEmailEnabled(true);
        auditService.record(token.getUser().getId(), "MFA_EMAIL_ENABLE", "USER_ACCOUNT",
            token.getUser().getId().toString(), "Email verification enabled");
    }

    @Transactional
    public void disableEmailMfa(String email) {
        UserAccount user = userByEmail(email);
        user.setMfaEmailEnabled(false);
        auditService.record(user.getId(), "MFA_EMAIL_DISABLE", "USER_ACCOUNT", user.getId().toString(), "Email verification disabled");
    }

    private AuthActionToken usableToken(String rawToken, AuthActionPurpose purpose) {
        if (rawToken == null || rawToken.isBlank()) throw new IllegalArgumentException("A valid token is required");
        AuthActionToken token = tokens.findByTokenHashAndPurpose(hash(rawToken), purpose)
            .orElseThrow(() -> new IllegalArgumentException("The token is invalid or has expired"));
        if (!token.isUsable(Instant.now())) throw new IllegalArgumentException("The token is invalid or has expired");
        return token;
    }

    private String issueToken(UserAccount user, AuthActionPurpose purpose, Duration ttl) {
        tokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(user.getId(), purpose);
        String rawToken = createOpaqueToken();
        tokens.save(new AuthActionToken(user, hash(rawToken), purpose, Instant.now().plus(ttl)));
        return rawToken;
    }

    private UserAccount userByEmail(String email) {
        return users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("User account not found"));
    }

    private void requireCurrentInstitution(UserAccount user) {
        if (!TenantContext.requireInstitutionId().equals(user.getInstitutionId())) {
            throw new IllegalArgumentException("The authentication challenge is invalid or has expired");
        }
    }

    private UUID actorId(String email) {
        return users.findByEmailIgnoreCase(email).map(UserAccount::getId).orElse(null);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("Passwords must be between 12 and 128 characters");
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasLower = password.chars().anyMatch(Character::isLowerCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        boolean hasSpecial = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch));
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new IllegalArgumentException(
                "Password must include uppercase and lowercase letters, a number, and a special character");
        }
    }

    @Transactional
    public void changePassword(String email, AuthDtos.ChangePasswordRequest request) {
        UserAccount user = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            auditService.record(user.getId(), "PASSWORD_CHANGE_FAILED", "USER_ACCOUNT",
                user.getId().toString(), "Current password verification failed");
            throw new IllegalArgumentException("Your current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("New password must be different from your current password");
        }
        validatePassword(request.newPassword());
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        users.save(user);
        auditService.record(user.getId(), "PASSWORD_CHANGED", "USER_ACCOUNT",
            user.getId().toString(), "User changed their account password");
        try {
            send(user.getEmail(), "Your password was changed",
                "Hello " + user.getFirstName() + ",\n\n"
                    + "This is a confirmation that your account password was just changed.\n\n"
                    + "If you did not make this change, contact your institution administrator immediately.");
        } catch (RuntimeException ignored) {
            // Do not roll back a valid password change if SMTP is unavailable.
        }
    }

    private void send(String recipient, String subject, String body) {
        try {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) throw new IllegalStateException("SMTP mail delivery is not configured");
            if (templateRenderer != null) {
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(mailFrom);
                helper.setTo(recipient);
                helper.setSubject(subject);
                helper.setText(body, templateRenderer.renderHtml(subject, body));
                sender.send(message);
            } else {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(mailFrom);
                message.setTo(recipient);
                message.setSubject(subject);
                message.setText(body);
                sender.send(message);
            }
        } catch (MessagingException | MailException exception) {
            throw new IllegalStateException("Authentication email could not be delivered. Check the SMTP configuration.", exception);
        }
    }

    private String createOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String createEmailCode() {
        return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private boolean matchesHash(String value, String expectedHash) {
        if (value == null) return false;
        return MessageDigest.isEqual(hash(value).getBytes(StandardCharsets.US_ASCII),
            expectedHash.getBytes(StandardCharsets.US_ASCII));
    }

    private String createTotpSecret() {
        byte[] secret = new byte[20];
        RANDOM.nextBytes(secret);
        StringBuilder result = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte value : secret) {
            buffer = (buffer << 8) | (value & 0xff);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                result.append(BASE32.charAt((buffer >> (bitsLeft - 5)) & 31));
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) result.append(BASE32.charAt((buffer << (5 - bitsLeft)) & 31));
        return result.toString();
    }

    private byte[] decodeBase32(String value) {
        String normalized = value.replace("=", "").toUpperCase(Locale.ROOT);
        byte[] result = new byte[normalized.length() * 5 / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (char character : normalized.toCharArray()) {
            int digit = BASE32.indexOf(character);
            if (digit < 0) throw new IllegalArgumentException("Invalid authenticator secret");
            buffer = (buffer << 5) | digit;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                result[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xff);
                bitsLeft -= 8;
            }
        }
        return result;
    }

    private boolean verifyTotp(String secret, String code, Instant now) {
        if (secret == null || code == null || !code.matches("\\d{6}")) return false;
        byte[] key = decodeBase32(secret);
        long counter = now.getEpochSecond() / 30;
        for (long offset = -1; offset <= 1; offset++) {
            if (MessageDigest.isEqual(totpCode(key, counter + offset).getBytes(StandardCharsets.US_ASCII),
                code.getBytes(StandardCharsets.US_ASCII))) return true;
        }
        return false;
    }

    private String totpCode(byte[] key, long counter) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(counter).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
                | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
            return String.format(Locale.ROOT, "%06d", binary % 1_000_000);
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("TOTP verification is unavailable", exception);
        }
    }
}
