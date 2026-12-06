package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffHiringDtos;
import com.server.TIMS.identity.domain.StaffContract;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffHiringApplication;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffStatusHistory;
import com.server.TIMS.identity.domain.StaffVacancy;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.identity.repository.StaffHiringApplicationRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffStatusHistoryRepository;
import com.server.TIMS.identity.repository.StaffVacancyRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.notifications.domain.NotificationCategory;
import com.server.TIMS.notifications.domain.NotificationChannel;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StaffHiringService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StaffVacancyRepository vacancies;
    private final StaffHiringApplicationRepository applications;
    private final StaffProfileRepository profiles;
    private final StaffContractRepository contracts;
    private final StaffStatusHistoryRepository statusHistory;
    private final StaffService staffService;
    private final UserAccountRepository users;
    private final AccountSecurityService accountSecurity;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notifications;
    private final AuditService audit;
    private final String frontendBaseUrl;

    public StaffHiringService(StaffVacancyRepository vacancies,
                              StaffHiringApplicationRepository applications,
                              StaffProfileRepository profiles,
                              StaffContractRepository contracts,
                              StaffStatusHistoryRepository statusHistory,
                              StaffService staffService,
                              UserAccountRepository users,
                              AccountSecurityService accountSecurity,
                              PasswordEncoder passwordEncoder,
                              NotificationService notifications,
                              AuditService audit,
                              @Value("${app.auth.frontend-base-url:http://localhost:3000}") String frontendBaseUrl) {
        this.vacancies = vacancies;
        this.applications = applications;
        this.profiles = profiles;
        this.contracts = contracts;
        this.statusHistory = statusHistory;
        this.staffService = staffService;
        this.users = users;
        this.accountSecurity = accountSecurity;
        this.passwordEncoder = passwordEncoder;
        this.notifications = notifications;
        this.audit = audit;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @Transactional(readOnly = true)
    public List<StaffHiringDtos.VacancyResponse> openVacancies() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return vacancies.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(vacancy -> vacancy.acceptsApplications(LocalDate.now()))
            .map(this::vacancyResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<StaffHiringDtos.VacancyResponse> vacancies() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return vacancies.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(this::vacancyResponse)
            .toList();
    }

    @Transactional
    public StaffHiringDtos.VacancyResponse createVacancy(StaffHiringDtos.VacancyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (request.closesOn().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Vacancy closing date must be today or later");
        }
        StaffVacancy vacancy = new StaffVacancy(request.title().trim(), clean(request.department()),
            request.employmentType().trim(), request.description().trim(), request.closesOn(), actorId);
        vacancy.assignInstitutionId(institutionId);
        vacancies.save(vacancy);
        audit.record(actorId, "CREATE_STAFF_VACANCY", "STAFF_VACANCY", vacancy.getId().toString(),
            "Draft staff vacancy created");
        return vacancyResponse(vacancy);
    }

    @Transactional
    public StaffHiringDtos.VacancyResponse publishVacancy(UUID vacancyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffVacancy vacancy = vacancy(vacancyId, institutionId);
        vacancy.publish();
        audit.record(actorId, "PUBLISH_STAFF_VACANCY", "STAFF_VACANCY", vacancyId.toString(),
            "Staff vacancy published for applications");
        return vacancyResponse(vacancy);
    }

    @Transactional
    public StaffHiringDtos.VacancyResponse closeVacancy(UUID vacancyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffVacancy vacancy = vacancy(vacancyId, institutionId);
        vacancy.close();
        audit.record(actorId, "CLOSE_STAFF_VACANCY", "STAFF_VACANCY", vacancyId.toString(),
            "Staff vacancy closed");
        return vacancyResponse(vacancy);
    }

    @Transactional(readOnly = true)
    public List<StaffHiringDtos.ApplicationResponse> applications() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return applications.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .map(application -> applicationResponse(application, institutionId))
            .toList();
    }

    @Transactional
    public StaffHiringDtos.ApplicationResponse apply(StaffHiringDtos.ApplicationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffVacancy vacancy = vacancy(request.vacancyId(), institutionId);
        if (!vacancy.acceptsApplications(LocalDate.now())) {
            throw new IllegalArgumentException("This vacancy is not accepting applications");
        }
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (applications.findByInstitutionIdAndVacancyIdAndEmailIgnoreCase(
            institutionId, vacancy.getId(), email).isPresent()) {
            throw new IllegalArgumentException("An application from this email already exists for the vacancy");
        }
        StaffHiringApplication application = new StaffHiringApplication(
            vacancy.getId(), request.firstName().trim(), request.lastName().trim(), email,
            clean(request.phone()), request.coverLetter().trim());
        application.assignInstitutionId(institutionId);
        applications.save(application);
        audit.recordForInstitution(institutionId, null, "SUBMIT_STAFF_APPLICATION",
            "STAFF_HIRING_APPLICATION", application.getId().toString(), "Candidate application received");
        return applicationResponse(application, institutionId);
    }

    @Transactional
    public StaffHiringDtos.ApplicationResponse review(UUID applicationId, StaffHiringDtos.ReviewRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffHiringApplication application = application(applicationId, institutionId);
        String decision = request.decision().trim().toUpperCase(java.util.Locale.ROOT);
        if ("SHORTLISTED".equals(decision)) {
            application.shortlist(clean(request.note()), actorId);
        } else if ("REJECTED".equals(decision)) {
            if (request.note() == null || request.note().isBlank()) {
                throw new IllegalArgumentException("A reason is required when rejecting an application");
            }
            application.reject(request.note().trim(), actorId);
        } else {
            throw new IllegalArgumentException("Decision must be SHORTLISTED or REJECTED");
        }
        audit.record(actorId, decision + "_STAFF_APPLICATION", "STAFF_HIRING_APPLICATION",
            applicationId.toString(), request.note() == null ? decision : request.note().trim());
        return applicationResponse(application, institutionId);
    }

    @Transactional
    public StaffHiringDtos.ApplicationResponse recordInterview(UUID applicationId,
                                                                StaffHiringDtos.InterviewRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffHiringApplication application = application(applicationId, institutionId);
        application.markInterviewed(clean(request.note()), actorId);
        audit.record(actorId, "INTERVIEW_STAFF_CANDIDATE", "STAFF_HIRING_APPLICATION",
            applicationId.toString(), request.note() == null ? "Interview completed" : request.note().trim());
        return applicationResponse(application, institutionId);
    }

    @Transactional
    public StaffHiringDtos.ApplicationResponse issueOffer(UUID applicationId, StaffHiringDtos.OfferRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffHiringApplication application = application(applicationId, institutionId);
        List<String> assignedRoles = staffService.validateHiringRoles(request.roleNames(), institutionId);
        if (request.endsOn() != null && request.endsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Contract end date cannot be before its start date");
        }
        if (request.probationEndsOn() != null && request.probationEndsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Probation cannot end before the contract starts");
        }
        if (request.endsOn() != null && request.probationEndsOn() != null
            && request.probationEndsOn().isAfter(request.endsOn())) {
            throw new IllegalArgumentException("Probation cannot end after the contract expires");
        }
        if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(request.employeeNumber().trim(), institutionId).isPresent()) {
            throw new IllegalArgumentException("Employee number is already in use");
        }
        if (contracts.existsByInstitutionIdAndReferenceIgnoreCase(
            institutionId, request.contractReference().trim())) {
            throw new IllegalArgumentException("Contract reference is already in use");
        }
        String rawToken = createToken();
        application.offer(request.employeeNumber().trim(), request.jobTitle().trim(),
            clean(request.department()), assignedRoles, request.employmentType().trim(), request.contractType().trim().toUpperCase(),
            request.contractReference().trim(), clean(request.contractNotes()), request.startsOn(), request.endsOn(),
            request.probationEndsOn(), hash(rawToken), Instant.now().plus(java.time.Duration.ofDays(14)), actorId);
        StaffVacancy vacancy = vacancy(application.getVacancyId(), institutionId);
        notifications.create(new NotificationDtos.CreateRequest(null, application.getEmail(), null,
            List.of(NotificationChannel.EMAIL), Map.of(), null, "Employment offer",
            "Hello " + application.getFirstName() + ",\n\n"
                + "You have received an employment offer for " + request.jobTitle().trim() + ". "
                + "Review the contract terms and accept or decline within 14 days:\n"
                + frontendBaseUrl + "/staff-offer?token=" + rawToken
                + "\n\nVacancy: " + vacancy.getTitle()
                + "\nStart date: " + request.startsOn()
                + "\nContract reference: " + request.contractReference().trim()
                + "\n\nIf you did not apply for this role, contact the institution."));
        audit.record(actorId, "ISSUE_STAFF_OFFER", "STAFF_HIRING_APPLICATION",
            applicationId.toString(), "Employment offer and contract terms sent to candidate");
        return applicationResponse(application, institutionId);
    }

    @Transactional
    public StaffHiringDtos.ApplicationResponse assignAccessRoles(
            UUID applicationId, StaffHiringDtos.AccessRolesRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffHiringApplication application = application(applicationId, institutionId);
        boolean accepted = "ACCEPTED".equals(application.getStatus());
        if (!accepted && !"OFFERED".equals(application.getStatus())) {
            throw new IllegalArgumentException("Access roles can only be assigned to an offer or accepted staff hire");
        }
        List<String> assignedRoles = staffService.validateHiringRoles(request.roleNames(), institutionId);
        if (accepted) {
            UserAccount account = users.findByIdAndInstitutionId(application.getStaffAccountId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Accepted staff account is unavailable"));
            staffService.assignHiringRoles(account, assignedRoles, institutionId, actorId);
        }
        application.assignAccessRoles(assignedRoles, actorId);
        audit.record(actorId, accepted ? "ASSIGN_HIRED_STAFF_ACCESS_ROLES" : "SET_OFFER_ACCESS_ROLES",
            "STAFF_HIRING_APPLICATION", applicationId.toString(),
            "System access roles set: " + String.join(", ", assignedRoles));
        return applicationResponse(application, institutionId);
    }

    @Transactional
    public StaffHiringDtos.CandidateDecisionResponse acceptOffer(String rawToken) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffHiringApplication application = offerApplication(rawToken, institutionId);
        if (!"OFFERED".equals(application.getStatus()) || application.offerExpired(Instant.now())) {
            throw new IllegalArgumentException("Offer is expired or no longer available");
        }
        if (application.getAccessRoleNames().isEmpty()) {
            throw new IllegalArgumentException(
                "This offer is missing its required system access role. Contact the hiring administrator to update the offer.");
        }
        if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(
            application.getEmployeeNumber(), institutionId).isPresent()) {
            throw new IllegalArgumentException("Employee number is already in use; contact the hiring administrator");
        }

        UserAccount account = users.findByEmailIgnoreCase(application.getEmail()).orElse(null);
        if (account != null && !institutionId.equals(account.getInstitutionId())) {
            throw new IllegalArgumentException("This email is already registered with another institution");
        }
        if (account != null && !account.isActive() && account.isEmailVerified()) {
            throw new IllegalArgumentException("This account is inactive; contact the hiring administrator before accepting");
        }
        if (account != null && profiles.findByAccountIdAndInstitutionId(account.getId(), institutionId).isPresent()) {
            throw new IllegalArgumentException("This candidate already has a staff profile");
        }
        if (account == null) {
            account = new UserAccount(application.getEmail(),
                passwordEncoder.encode(UUID.randomUUID().toString()),
                application.getFirstName(), application.getLastName(), institutionId);
            account.invite();
            account.assignInstitutionId(institutionId);
            users.save(account);
        }
        staffService.assignHiringRoles(account, application.getAccessRoleNames(),
            institutionId, application.getAccessRolesAssignedBy());

        StaffProfile profile = new StaffProfile(account.getId(), application.getEmployeeNumber(),
            application.getJobTitle(), application.getDepartment(), application.getEmploymentType(),
            application.getStartsOn(), application.getPhone());
        profile.assignInstitutionId(institutionId);
        profiles.save(profile);

        StaffContract contract = new StaffContract(account.getId(), application.getContractType(),
            application.getContractReference(), application.getStartsOn(), application.getEndsOn(),
            application.getContractNotes(), application.getReviewedBy());
        contract.assignInstitutionId(institutionId);
        contract.setProbationEndsOn(application.getProbationEndsOn());
        contracts.save(contract);

        StaffStatusHistory history = new StaffStatusHistory(account.getId(), null, StaffEmploymentStatus.ACTIVE,
            "Employment offer and contract accepted", application.getReviewedBy());
        history.assignInstitutionId(institutionId);
        statusHistory.save(history);
        application.accept(account.getId());
        vacancy(application.getVacancyId(), institutionId).markFilled();

        if (!account.isActive()) {
            accountSecurity.resendStaffInvitation(account.getId(), application.getReviewedBy());
        }
        audit.recordForInstitution(institutionId, application.getReviewedBy(), "ACCEPT_STAFF_OFFER",
            "STAFF_HIRING_APPLICATION", application.getId().toString(),
            "Candidate accepted offer; staff profile, contract, and assigned access roles created");
        return new StaffHiringDtos.CandidateDecisionResponse("ACCEPTED",
            "Offer accepted. An account activation email has been sent when required.");
    }

    @Transactional
    public StaffHiringDtos.CandidateDecisionResponse declineOffer(String rawToken) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffHiringApplication application = offerApplication(rawToken, institutionId);
        if (!"OFFERED".equals(application.getStatus()) || application.offerExpired(Instant.now())) {
            throw new IllegalArgumentException("Offer is expired or no longer available");
        }
        application.decline();
        audit.recordForInstitution(institutionId, application.getReviewedBy(), "DECLINE_STAFF_OFFER",
            "STAFF_HIRING_APPLICATION", application.getId().toString(), "Candidate declined employment offer");
        return new StaffHiringDtos.CandidateDecisionResponse("DECLINED", "Offer declined.");
    }

    private StaffHiringApplication offerApplication(String rawToken, UUID institutionId) {
        if (rawToken == null || rawToken.isBlank()) throw new IllegalArgumentException("Offer token is required");
        return applications.findByInstitutionIdAndOfferTokenHash(institutionId, hash(rawToken.trim()))
            .orElseThrow(() -> new IllegalArgumentException("Offer token is invalid or has already been used"));
    }

    private StaffVacancy vacancy(UUID id, UUID institutionId) {
        return vacancies.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff vacancy not found"));
    }

    private StaffHiringApplication application(UUID id, UUID institutionId) {
        return applications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff hiring application not found"));
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails user)) {
            throw new IllegalStateException("Authenticated staff administrator is required");
        }
        return user.getUserId();
    }

    private StaffHiringDtos.VacancyResponse vacancyResponse(StaffVacancy vacancy) {
        return new StaffHiringDtos.VacancyResponse(vacancy.getId(), vacancy.getTitle(),
            vacancy.getDepartment(), vacancy.getEmploymentType(), vacancy.getDescription(),
            vacancy.getClosesOn(), vacancy.getStatus(), vacancy.getCreatedAt());
    }

    private StaffHiringDtos.ApplicationResponse applicationResponse(
            StaffHiringApplication application, UUID institutionId) {
        String vacancyTitle = vacancy(application.getVacancyId(), institutionId).getTitle();
        List<String> roleNames = application.getAccessRoleNames();
        if ("ACCEPTED".equals(application.getStatus()) && application.getStaffAccountId() != null) {
            roleNames = users.findByIdAndInstitutionId(application.getStaffAccountId(), institutionId)
                .map(account -> account.getRoles().stream().map(role -> role.getName()).sorted().toList())
                .orElse(roleNames);
        }
        return new StaffHiringDtos.ApplicationResponse(application.getId(), application.getVacancyId(),
            vacancyTitle, application.getFirstName(), application.getLastName(), application.getEmail(),
            application.getPhone(), application.getCoverLetter(), application.getStatus(),
            application.getDecisionNote(), application.getSubmittedAt(), application.getEmployeeNumber(),
            application.getJobTitle(), application.getEmploymentType(), roleNames, application.getContractType(),
            application.getContractReference(), application.getStartsOn(), application.getEndsOn(),
            application.getOfferExpiresAt(), application.getAcceptedAt(), application.getStaffAccountId());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String createToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable");
        }
    }
}
