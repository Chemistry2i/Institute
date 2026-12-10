package com.server.TIMS.admissions.applicant.api;

import com.server.TIMS.admissions.api.AdmissionsDtos;
import com.server.TIMS.admissions.applicant.application.ApplicantAccountService;
import com.server.TIMS.admissions.application.AdmissionsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admissions/portal/account")
public class ApplicantAccountController {
    private final ApplicantAccountService accounts;
    private final AdmissionsService admissions;

    public ApplicantAccountController(ApplicantAccountService accounts, AdmissionsService admissions) {
        this.accounts = accounts;
        this.admissions = admissions;
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody ApplicantAccountDtos.RegisterRequest request) {
        accounts.register(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ApplicantAccountDtos.AccountSessionResponse login(
            @Valid @RequestBody ApplicantAccountDtos.LoginRequest request) {
        return accounts.login(request);
    }

    @PostMapping("/verify")
    public ApplicantAccountDtos.VerificationResponse verify(
            @Valid @RequestBody ApplicantAccountDtos.VerifyRequest request) {
        return accounts.verify(request);
    }

    @PostMapping("/verification/resend")
    public ResponseEntity<Void> resend(
            @Valid @RequestBody ApplicantAccountDtos.ResendRequest request) {
        accounts.resend(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset/request")
    public ResponseEntity<Void> requestPasswordReset(
            @Valid @RequestBody ApplicantAccountDtos.PasswordResetStartRequest request) {
        accounts.startPasswordReset(request.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ApplicantAccountDtos.PasswordResetRequest request) {
        accounts.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ApplicantAccountDtos.ApplicantAccountResponse currentAccount(
            @RequestHeader("X-Applicant-Token") String token) {
        return accounts.currentAccount(token);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("X-Applicant-Token") String token) {
        accounts.logout(token);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/applications")
    public List<AdmissionsDtos.ApplicationResponse> applications(
            @RequestHeader("X-Applicant-Token") String token) {
        return admissions.applicantApplications(accounts.requireAccountId(token));
    }

    @PostMapping("/applications")
    public ResponseEntity<ApplicantAccountDtos.ApplicationCreatedResponse> submitApplication(
            @RequestHeader("X-Applicant-Token") String token,
            @Valid @RequestBody AdmissionsDtos.ApplicationSubmissionRequest request) {
        var accountId = accounts.requireVerifiedContactMatches(token, request.email(), request.phone());
        var created = admissions.submit(request, accountId);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApplicantAccountDtos.ApplicationCreatedResponse(created.reference()));
    }

    @PostMapping("/applications/claim")
    public AdmissionsDtos.ApplicationResponse claimApplication(
            @RequestHeader("X-Applicant-Token") String token,
            @Valid @RequestBody ApplicantAccountDtos.ClaimApplicationRequest request) {
        var account = accounts.currentAccount(token);
        return admissions.claimApplicantApplication(request.reference(), request.legacyAccessToken(),
            account.id(), account.email(), account.phone());
    }
}
