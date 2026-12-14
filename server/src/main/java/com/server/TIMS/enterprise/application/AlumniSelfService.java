package com.server.TIMS.enterprise.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.enterprise.api.EnterpriseDtos;
import com.server.TIMS.enterprise.domain.AlumniProfile;
import com.server.TIMS.enterprise.repository.AlumniProfileRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AlumniSelfService {
    private final AlumniProfileRepository alumniProfiles;
    private final UserAccountRepository users;
    private final AuditService audit;

    public AlumniSelfService(AlumniProfileRepository alumniProfiles, UserAccountRepository users, AuditService audit) {
        this.alumniProfiles = alumniProfiles; this.users = users; this.audit = audit;
    }

    public record AlumniSelfUpdateRequest(String employer, String jobTitle, String email, String phone, boolean mentorshipOptIn) {}

    private AlumniProfile myProfile() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) throw new IllegalArgumentException("Alumni record not found for current user");
        UUID institutionId = TenantContext.requireInstitutionId();
        return alumniProfiles.findByInstitutionIdAndEmailIgnoreCase(institutionId, auth.getName())
            .orElseThrow(() -> new IllegalArgumentException("Alumni record not found for current user"));
    }

    @Transactional(readOnly = true)
    public EnterpriseDtos.AlumniResponse myProfileResponse() { return response(myProfile()); }

    @Transactional
    public EnterpriseDtos.AlumniResponse updateMyProfile(AlumniSelfUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AlumniProfile profile = myProfile();
        profile.updateSelfServiceDetails(request.employer(), request.jobTitle(), request.email(), request.phone(), request.mentorshipOptIn());
        alumniProfiles.save(profile);
        UUID actor = users.findByEmailIgnoreCaseAndInstitutionId(
            SecurityContextHolder.getContext().getAuthentication().getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
        audit.record(actor, "UPDATE", "ALUMNI_PROFILE", profile.getId().toString(), "Alumni self-service profile update");
        return response(profile);
    }

    private EnterpriseDtos.AlumniResponse response(AlumniProfile p) {
        return new EnterpriseDtos.AlumniResponse(p.getId(), p.getStudentId(), p.getGraduationYear(), p.getProgrammeName(),
            p.getAwardClassification(), p.getEmployer(), p.getJobTitle(), p.getEmail(), p.getPhone(), p.isMentorshipOptIn(), p.getCreatedAt());
    }
}
