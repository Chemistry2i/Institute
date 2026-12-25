package com.server.TIMS.admissions.applicant.application;

import com.server.TIMS.admissions.applicant.api.ApplicantAccountDtos;
import com.server.TIMS.admissions.applicant.domain.ApplicantAccountChallenge;
import com.server.TIMS.admissions.applicant.domain.ApplicantAccountChallengePurpose;
import com.server.TIMS.admissions.applicant.domain.ApplicantPortalAccount;
import com.server.TIMS.admissions.applicant.domain.ApplicantPortalSession;
import com.server.TIMS.admissions.applicant.repository.ApplicantAccountChallengeRepository;
import com.server.TIMS.admissions.applicant.repository.ApplicantPortalAccountRepository;
import com.server.TIMS.admissions.applicant.repository.ApplicantPortalSessionRepository;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class ApplicantAccountService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long CHALLENGE_LIFETIME_SECONDS = 600;
    private static final long RESEND_COOLDOWN_SECONDS = 60;
    private static final long SESSION_LIFETIME_SECONDS = 43_200;
    private static final int MAX_PHONE_CODES_PER_HOUR = 3;

    private final ApplicantPortalAccountRepository accounts;
    private final ApplicantAccountChallengeRepository challenges;
    private final ApplicantPortalSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notifications;
    private final String unknownAccountPasswordHash;

    public ApplicantAccountService(ApplicantPortalAccountRepository accounts,
                                   ApplicantAccountChallengeRepository challenges,
                                   ApplicantPortalSessionRepository sessions,
                                   PasswordEncoder passwordEncoder,
                                   NotificationService notifications) {
        this.accounts = accounts;
        this.challenges = challenges;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.notifications = notifications;
        this.unknownAccountPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public void register(ApplicantAccountDtos.RegisterRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phone());
        validatePhone(phone);
        validatePassword(request.password());
        if (accounts.existsByInstitutionIdAndEmailIgnoreCase(institutionId, email)
            || accounts.existsByInstitutionIdAndPhone(institutionId, phone)) {
            return;
        }

        ApplicantPortalAccount account = new ApplicantPortalAccount(email, phone,
            passwordEncoder.encode(request.password()), request.firstName().trim(), request.lastName().trim());
        account.assignInstitutionId(institutionId);
        accounts.save(account);
        issueChallenge(account, ApplicantAccountChallengePurpose.EMAIL_VERIFICATION);
        issueChallenge(account, ApplicantAccountChallengePurpose.PHONE_VERIFICATION);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public ApplicantAccountDtos.VerificationResponse verify(ApplicantAccountDtos.VerifyRequest request) {
        if (request.purpose() == null || request.purpose() == ApplicantAccountChallengePurpose.PASSWORD_RESET) {
            throw new IllegalArgumentException("Select an email or phone verification code");
        }
        ApplicantPortalAccount account = findAccountForUpdate(request.email());
        ApplicantAccountChallenge challenge = latestChallenge(account, request.purpose());
        consumeChallenge(challenge, request.code());
        Instant now = Instant.now();
        if (request.purpose() == ApplicantAccountChallengePurpose.EMAIL_VERIFICATION) {
            account.verifyEmail(now);
        } else {
            account.verifyPhone(now);
        }
        return verificationResponse(account, "Contact verification updated.");
    }

    @Transactional
    public void resend(ApplicantAccountDtos.ResendRequest request) {
        if (request.purpose() == null || request.purpose() == ApplicantAccountChallengePurpose.PASSWORD_RESET) {
            throw new IllegalArgumentException("Select email or phone verification");
        }
        ApplicantPortalAccount account = accounts.findByInstitutionIdAndEmailIgnoreCase(
            TenantContext.requireInstitutionId(), normalizeEmail(request.email())).orElse(null);
        if (account == null) return;
        boolean alreadyVerified = request.purpose() == ApplicantAccountChallengePurpose.EMAIL_VERIFICATION
            ? account.getEmailVerifiedAt() != null : account.getPhoneVerifiedAt() != null;
        if (!alreadyVerified) issueChallenge(account, request.purpose());
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public ApplicantAccountDtos.AccountSessionResponse login(ApplicantAccountDtos.LoginRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String identifier = request.identifier().trim();
        ApplicantPortalAccount account;
        if (identifier.contains("@")) {
            account = accounts.findForUpdateByInstitutionIdAndEmail(
                institutionId, normalizeEmail(identifier)).orElse(null);
        } else {
            var matches = accounts.findForUpdateByInstitutionIdAndPhone(
                institutionId, normalizePhone(identifier));
            account = matches.size() == 1 ? matches.get(0) : null;
        }
        if (account == null) {
            passwordEncoder.matches(request.password(), unknownAccountPasswordHash);
            throw new IllegalArgumentException("Email, phone number, or password is invalid");
        }
        Instant now = Instant.now();
        if (account.getLockedUntil() != null && account.getLockedUntil().isAfter(now)) {
            throw new IllegalArgumentException("Sign-in is temporarily locked. Try again later.");
        }
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            account.recordFailedLogin(now);
            throw new IllegalArgumentException("Email, phone number, or password is invalid");
        }
        if (!account.isVerified()) {
            throw new IllegalArgumentException("Verify your email address or phone number before signing in");
        }
        account.recordSuccessfulLogin(now);
        String token = createToken();
        ApplicantPortalSession session = new ApplicantPortalSession(account.getId(), hashToken(token),
            now, now.plusSeconds(SESSION_LIFETIME_SECONDS));
        session.assignInstitutionId(institutionId);
        sessions.save(session);
        return new ApplicantAccountDtos.AccountSessionResponse(token, session.getExpiresAt(), toResponse(account));
    }

    @Transactional(readOnly = true)
    public ApplicantAccountDtos.ApplicantAccountResponse currentAccount(String token) {
        ApplicantPortalAccount account = requireAccountForSession(token);
        return toResponse(account);
    }

    @Transactional
    public void logout(String token) {
        if (token == null || token.isBlank()) return;
        sessions.findByInstitutionIdAndTokenHash(TenantContext.requireInstitutionId(), hashToken(token))
            .filter(session -> session.isActive(Instant.now()))
            .ifPresent(session -> session.revoke(Instant.now()));
    }

    @Transactional
    public void startPasswordReset(String email) {
        accounts.findByInstitutionIdAndEmailIgnoreCase(TenantContext.requireInstitutionId(),
            normalizeEmail(email)).ifPresent(account ->
                issueChallenge(account, ApplicantAccountChallengePurpose.PASSWORD_RESET));
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public void resetPassword(ApplicantAccountDtos.PasswordResetRequest request) {
        validatePassword(request.newPassword());
        ApplicantPortalAccount account = findAccountForUpdate(request.email());
        ApplicantAccountChallenge challenge = latestChallenge(account, ApplicantAccountChallengePurpose.PASSWORD_RESET);
        consumeChallenge(challenge, request.code());
        Instant now = Instant.now();
        account.changePassword(passwordEncoder.encode(request.newPassword()), now);
        sessions.findAllByInstitutionIdAndAccountIdAndRevokedAtIsNull(
            TenantContext.requireInstitutionId(), account.getId()).forEach(session -> session.revoke(now));
    }

    @Transactional(readOnly = true)
    public UUID requireAccountId(String token) {
        return requireAccountForSession(token).getId();
    }

    @Transactional(readOnly = true)
    public UUID requireVerifiedContactMatches(String token, String email, String phone) {
        ApplicantPortalAccount account = requireAccountForSession(token);
        if (!account.getEmail().equals(normalizeEmail(email))
            || !account.getPhone().equals(normalizePhone(phone))) {
            throw new IllegalArgumentException("Application email and phone must match your verified account");
        }
        return account.getId();
    }

    @Transactional(readOnly = true)
    public boolean ownsApplication(AdmissionApplication application, String token) {
        if (token == null || token.isBlank()) return false;
        return sessions.findByInstitutionIdAndTokenHash(
                TenantContext.requireInstitutionId(), hashToken(token))
            .filter(session -> session.isActive(Instant.now()))
            .map(session -> session.getAccountId().equals(application.getApplicantAccountId()))
            .orElse(false);
    }

    @org.springframework.beans.factory.annotation.Value("${app.admissions.session.idle-timeout-minutes:30}")
    private long idleTimeoutMinutes = 30L;

    private java.time.Duration idleTimeout() {
        return java.time.Duration.ofMinutes(Math.max(1L, idleTimeoutMinutes));
    }

    private ApplicantPortalAccount requireAccountForSession(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Applicant account session is required");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        Instant now = Instant.now();
        ApplicantPortalSession session = sessions.findByInstitutionIdAndTokenHash(institutionId, hashToken(token))
            .filter(value -> value.isActive(now, idleTimeout()))
            .orElseThrow(() -> new IllegalArgumentException("Applicant account session has expired"));
        session.touch(now);
        sessions.save(session);
        return accounts.findById(session.getAccountId())
            .filter(account -> institutionId.equals(account.getInstitutionId()) && account.isVerified())
            .orElseThrow(() -> new IllegalArgumentException("Applicant account is unavailable"));
    }

    private ApplicantPortalAccount findAccountForUpdate(String email) {
        return accounts.findForUpdateByInstitutionIdAndEmail(
                TenantContext.requireInstitutionId(), normalizeEmail(email))
            .orElseThrow(() -> new IllegalArgumentException("Verification code is invalid or expired"));
    }

    private ApplicantAccountChallenge latestChallenge(ApplicantPortalAccount account,
            ApplicantAccountChallengePurpose purpose) {
        return challenges.findTopByInstitutionIdAndAccountIdAndPurposeOrderByCreatedAtDesc(
                TenantContext.requireInstitutionId(), account.getId(), purpose)
            .orElseThrow(() -> new IllegalArgumentException("Verification code is invalid or expired"));
    }

    private void consumeChallenge(ApplicantAccountChallenge challenge, String code) {
        Instant now = Instant.now();
        if (!challenge.isUsable(now)) {
            throw new IllegalArgumentException("Verification code is invalid or expired");
        }
        if (!passwordEncoder.matches(code, challenge.getCodeHash())) {
            challenge.recordFailedAttempt();
            throw new IllegalArgumentException("Verification code is invalid or expired");
        }
        challenge.consume(now);
    }

    private void issueChallenge(ApplicantPortalAccount account, ApplicantAccountChallengePurpose purpose) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Instant now = Instant.now();
        if (purpose == ApplicantAccountChallengePurpose.PHONE_VERIFICATION
            && challenges.countByPhoneAndPurposeSince(institutionId, account.getPhone(), purpose,
                now.minusSeconds(3600)) >= MAX_PHONE_CODES_PER_HOUR) {
            throw new IllegalArgumentException("Too many phone verification messages were requested. Try again later.");
        }
        ApplicantAccountChallenge previous = challenges.findTopByInstitutionIdAndAccountIdAndPurposeOrderByCreatedAtDesc(
            institutionId, account.getId(), purpose).orElse(null);
        if (previous != null && previous.getCreatedAt().plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(now)) {
            throw new IllegalArgumentException("Please wait before requesting another verification code");
        }
        if (previous != null && previous.getConsumedAt() == null) previous.consume(now);

        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        ApplicantAccountChallenge challenge = new ApplicantAccountChallenge(account.getId(), purpose,
            passwordEncoder.encode(code), now, now.plusSeconds(CHALLENGE_LIFETIME_SECONDS));
        challenge.assignInstitutionId(institutionId);
        challenges.save(challenge);

        if (purpose == ApplicantAccountChallengePurpose.PHONE_VERIFICATION) {
            notifications.queueSystemSms(institutionId, account.getPhone(),
                "Your applicant portal verification code is " + code + ". It expires in 10 minutes.");
        } else {
            String subject = purpose == ApplicantAccountChallengePurpose.PASSWORD_RESET
                ? "Applicant portal password reset" : "Verify your applicant portal email";
            notifications.queueSystemEmail(institutionId, null, account.getEmail(), subject,
                "Your applicant portal verification code is " + code + ". It expires in 10 minutes. "
                    + "If you did not request this, you can ignore this message.");
        }
    }

    private ApplicantAccountDtos.ApplicantAccountResponse toResponse(ApplicantPortalAccount account) {
        return new ApplicantAccountDtos.ApplicantAccountResponse(account.getId(), account.getFirstName(),
            account.getLastName(), account.getEmail(), account.getPhone(),
            account.getEmailVerifiedAt() != null, account.getPhoneVerifiedAt() != null);
    }

    private ApplicantAccountDtos.VerificationResponse verificationResponse(ApplicantPortalAccount account, String message) {
        return new ApplicantAccountDtos.VerificationResponse(account.getEmailVerifiedAt() != null,
            account.getPhoneVerifiedAt() != null, message);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        return phone.trim().replaceAll("[\\s()-]", "");
    }

    private void validatePhone(String phone) {
        if (!phone.matches("^\\+[1-9][0-9]{7,14}$")) {
            throw new IllegalArgumentException("Phone numbers must use international E.164 format, such as +256700123456");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("Passwords must be between 12 and 128 characters");
        }
    }

    private String createToken() {
        byte[] value = new byte[32];
        RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
