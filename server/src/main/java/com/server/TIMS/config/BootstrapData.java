package com.server.TIMS.config;

import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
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
                                   UserAccountRepository users, InstitutionRepository institutions,
                                   PasswordEncoder passwordEncoder,
                                   @Value("${app.bootstrap.admin-email:}") String adminEmail,
                                   @Value("${app.bootstrap.admin-password:}") String adminPassword,
                                   @Value("${app.bootstrap.allow-admin-password-reset:false}") boolean allowAdminPasswordReset) {
        return args -> {
            boolean resetAdminPassword = java.util.Arrays.asList(args).contains("--reset-bootstrap-admin-password");
            if (resetAdminPassword && !allowAdminPasswordReset) {
                throw new IllegalStateException("Bootstrap admin password reset is allowed only in the local profile.");
            }
            seed(roles, permissions, users, institutions, passwordEncoder, adminEmail, adminPassword,
                resetAdminPassword);
        };
    }

    @Transactional
    void seed(RoleRepository roles, PermissionRepository permissions, UserAccountRepository users,
              InstitutionRepository institutions, PasswordEncoder passwordEncoder, String adminEmail,
              String adminPassword, boolean resetAdminPassword) {
        if (resetAdminPassword && (adminEmail.isBlank() || adminPassword.isBlank())) {
            throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to reset the bootstrap admin password.");
        }
        Map<String, String> permissionDefinitions = Map.ofEntries(
            Map.entry("institution:read", "Read institution configuration"),
            Map.entry("institution:write", "Manage institution configuration"),
            Map.entry("audit:read", "Read tenant audit events"),
            Map.entry("user:read", "Read user accounts"),
            Map.entry("user:write", "Manage user accounts"),
            Map.entry("staff:read", "Read staff profiles and employment history"),
            Map.entry("staff:write", "Manage staff profiles, roles, and employment status"),
            Map.entry("student:read", "Read student records"),
            Map.entry("student:write", "Manage student records"),
            Map.entry("student:self:read", "Read the authenticated student's own registrations and published results"),
            Map.entry("student:self:registration:write", "Add courses and request drops for the authenticated student"),
            Map.entry("student:self:documents", "Upload and read the authenticated student's own documents"),
            Map.entry("student:self:profile:read", "Read the authenticated student's own profile"),
            Map.entry("student:self:profile:write", "Update the authenticated student's contact profile"),
            Map.entry("student:sponsor:self:manage", "Manage sponsor requests and consent for the authenticated student"),
            Map.entry("student:sponsor:self:read", "Read students linked to the authenticated sponsor account"),
            Map.entry("student:account:link", "Link and unlink verified student accounts"),
            Map.entry("student:sponsor:manage", "Request and view student sponsor relationships"),
            Map.entry("student:lifecycle:approve", "Approve student lifecycle requests"),
            Map.entry("student:documents:verify", "Verify student documents"),
            Map.entry("academic:read", "Read academic structure"),
            Map.entry("academic:write", "Manage academic structure"),
            Map.entry("teaching:assignment:manage", "Manage lecturer and tutor assignments"),
            Map.entry("teaching:lecturer:self:read", "Read assigned lecturer offerings and sessions"),
            Map.entry("teaching:lecturer:self:write", "Record attendance and submit marks for assigned offerings"),
            Map.entry("teaching:tutor:self:read", "Read assigned tutor groups and students"),
            Map.entry("teaching:tutor:self:write", "Manage follow-ups for assigned tutor students"),
            Map.entry("learning:read", "Read course spaces, resources, assignments, and submissions"),
            Map.entry("learning:write", "Manage resources and assignments in assigned course spaces"),
            Map.entry("learning:grade", "Review and grade course assignment submissions"),
            Map.entry("learning:manage", "Manage learning across all course spaces"),
            Map.entry("student:self:learning:write", "Submit and resubmit work for the authenticated student's assignments"),
            Map.entry("timetabling:read", "Read teaching rooms, offerings, and sessions"),
            Map.entry("timetabling:write", "Manage teaching rooms, offerings, and sessions"),
            Map.entry("attendance:read", "Read institution-wide attendance records"),
            Map.entry("attendance:write", "Record and review institution-wide attendance"),
            Map.entry("registration:read", "Read course registrations"),
            Map.entry("registration:write", "Manage course registrations"),
            Map.entry("registration:confirm", "Review and approve central and semester registrations"),
            Map.entry("examinations:write", "Manage examination assessment, marks, and results"),
            Map.entry("finance:read", "Read invoices, payments, and student accounts"),
            Map.entry("finance:self:read", "Read the authenticated student's own finance statement"),
            Map.entry("finance:write", "Manage billing, payment allocation, refunds, and reconciliation"),
            Map.entry("finance:approve", "Approve financial adjustments, refunds, and payment reversals"),
            Map.entry("scholarships:read", "Read scholarship programs, applications, and sponsor allocations"),
            Map.entry("scholarships:write", "Manage scholarship programs and applications"),
            Map.entry("scholarships:approve", "Review and decide scholarship applications"),
            Map.entry("accommodation:read", "Read residences, housing applications, allocations, and maintenance"),
            Map.entry("accommodation:write", "Manage residence inventory, applications, allocations, and maintenance"),
            Map.entry("accommodation:manage", "Manage resident check-in and check-out"),
            Map.entry("student:self:accommodation:write", "Submit and withdraw the authenticated student's housing application"),
            Map.entry("internship:read", "Read internship placements, logbooks, and research projects"),
            Map.entry("internship:manage", "Manage internship hosts, placements, and research allocations"),
            Map.entry("internship:review", "Review placement requests, logbooks, and research proposals"),
            Map.entry("internship:supervise", "Review assigned placements and supervise assigned research projects"),
            Map.entry("internship:ethics", "Review ethics submissions and decisions for research projects"),
            Map.entry("student:self:internship:write", "Submit internship requests, logbook entries, and research proposals"),
            Map.entry("welfare:read", "Read confidential institution-wide student welfare cases"),
            Map.entry("welfare:manage", "Manage confidential welfare cases, appointments, referrals, and follow-ups"),
            Map.entry("welfare:sensitive:read", "Read encrypted internal welfare notes and sensitive case details"),
            Map.entry("welfare:assigned:read", "Read and update welfare cases assigned to the authenticated support worker"),
            Map.entry("student:self:welfare:write", "Submit confidential welfare requests and appointment requests"),
            Map.entry("graduation:read", "Read graduation candidates, ceremonies, and alumni records"),
            Map.entry("graduation:manage", "Manage graduation candidate clearances and ceremony operations"),
            Map.entry("graduation:alumni:manage", "Manage alumni profiles and engagement records"),
            Map.entry("quality:read", "Read quality evaluations, programme reviews, surveys, and improvement actions"),
            Map.entry("quality:manage", "Manage quality surveys, programme reviews, evidence, and improvement actions"),
            Map.entry("quality:review", "Make independent programme review and action verification decisions"),
            Map.entry("quality:publish", "Publish quality survey aggregate results"),
            Map.entry("student:self:quality:write", "Submit eligible course evaluation and survey responses"),
            Map.entry("procurement:read", "Read suppliers, purchasing, inventory, and asset records"),
            Map.entry("procurement:manage", "Manage suppliers, requisitions, inventory items, and purchase orders"),
            Map.entry("procurement:approve", "Approve or reject procurement requisitions"),
            Map.entry("procurement:receive", "Record purchase order deliveries"),
            Map.entry("procurement:stock", "Issue and adjust inventory stock"),
            Map.entry("procurement:assets", "Manage institutional assets and lifecycle status"),
            Map.entry("operations:read", "Read operational module records"),
            Map.entry("operations:write", "Manage operational module records"),
            Map.entry("reports:read", "Read institutional reports"),
            Map.entry("reports:write", "Create and manage regulatory export records"),
            Map.entry("admissions:read", "Read admissions applications"),
            Map.entry("admissions:review", "Review and screen admissions applications"),
            Map.entry("admissions:documents:verify", "Verify admissions documents"),
            Map.entry("admissions:offer", "Issue and manage admission offers"),
            Map.entry("admissions:matriculate", "Clear and matriculate accepted applicants"),
            Map.entry("admissions:central-registration", "Review and approve central registration"),
            Map.entry("admissions:intake:manage", "Manage admissions intakes"),
            Map.entry("admissions:report", "Read admissions reports"),
            Map.entry("library:read", "Read library catalogue and circulation"),
            Map.entry("library:write", "Manage library catalogue, loans, and clearances"),
            Map.entry("documents:read", "Read official document templates and issue history"),
            Map.entry("documents:write", "Manage and issue official documents"),
            Map.entry("documents:approve", "Independently review and approve official document templates"),
            Map.entry("documents:self:request", "Request and read the authenticated student's official documents"),
            Map.entry("communications:read", "Read notifications and communications"),
            Map.entry("communications:write", "Create and retry notifications"),
            Map.entry("communications:approve", "Independently approve institutional communication campaigns"),
            Map.entry("administration:read", "Read system health and integration configuration status"),
            Map.entry("administration:manage", "Manage institution administration, maintenance, security, and retention reviews"),
            Map.entry("communications:self:preferences", "Manage the authenticated student's notification preferences")
        );
        permissionDefinitions.forEach((code, description) -> permissions.findById(code).orElseGet(() -> permissions.save(new Permission(code, description))));

        Role administrator = roles.findById("SUPER_ADMINISTRATOR").orElseGet(() -> roles.save(new Role("SUPER_ADMINISTRATOR", "Full system administration")));
        administrator.getPermissions().addAll(permissions.findAll());
        roles.save(administrator);

        Role academicRegistrar = roles.findById("ACADEMIC_REGISTRAR")
            .orElseGet(() -> roles.save(new Role("ACADEMIC_REGISTRAR", "Academic structure and teaching administration")));
        academicRegistrar.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "academic:read", "academic:write", "student:read", "staff:read",
            "teaching:assignment:manage", "timetabling:read", "timetabling:write",
            "attendance:read", "attendance:write", "registration:read", "registration:write",
            "admissions:report",
            "learning:read", "learning:write", "learning:grade", "learning:manage",
            "graduation:read", "graduation:manage")));
        roles.save(academicRegistrar);

        Role examinationOfficer = roles.findById("EXAMINATION_OFFICER")
            .orElseGet(() -> roles.save(new Role("EXAMINATION_OFFICER", "Examination assessment, marking, and publication")));
        examinationOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "academic:read", "examinations:read", "examinations:write", "examinations:permits", "student:read")));
        roles.save(examinationOfficer);

        Role lecturer = roles.findById("LECTURER")
            .orElseGet(() -> roles.save(new Role("LECTURER", "Assigned teaching and course sessions")));
        lecturer.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("teaching:lecturer:self:read", "teaching:lecturer:self:write",
                "learning:read", "learning:write", "learning:grade",
                "internship:read", "internship:supervise", "internship:review")));
        roles.save(lecturer);

        Role learningCoordinator = roles.findById("LEARNING_COORDINATOR")
            .orElseGet(() -> roles.save(new Role("LEARNING_COORDINATOR", "Course resources, assignments, and academic feedback")));
        learningCoordinator.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "learning:read", "learning:write", "learning:grade", "learning:manage")));
        roles.save(learningCoordinator);

        Role classTutor = roles.findById("CLASS_TUTOR")
            .orElseGet(() -> roles.save(new Role("CLASS_TUTOR", "Assigned tutor groups and students")));
        classTutor.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("teaching:tutor:self:read", "teaching:tutor:self:write", "welfare:assigned:read")));
        roles.save(classTutor);

        Role student = roles.findById("STUDENT")
            .orElseGet(() -> roles.save(new Role("STUDENT", "Student self-service academic, profile, and account records")));
        student.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("student:self:read", "student:self:registration:write",
                "student:self:learning:write", "student:self:documents",
                "student:self:profile:read", "student:self:profile:write",
                "student:sponsor:self:manage",
                "student:self:accommodation:write",
                "student:self:internship:write",
                "student:self:welfare:write",
                "student:self:quality:write",
                "finance:self:read", "documents:self:request", "communications:self:preferences")));
        roles.save(student);

        Role internshipCoordinator = roles.findById("INTERNSHIP_COORDINATOR")
            .orElseGet(() -> roles.save(new Role("INTERNSHIP_COORDINATOR", "Internship placement and student research coordination")));
        internshipCoordinator.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "internship:read", "internship:manage", "internship:review", "internship:supervise",
            "internship:ethics", "student:read", "academic:read")));
        roles.save(internshipCoordinator);

        Role welfareOfficer = roles.findById("WELFARE_OFFICER")
            .orElseGet(() -> roles.save(new Role("WELFARE_OFFICER", "Confidential student welfare case coordination")));
        welfareOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "welfare:read", "welfare:manage", "student:read")));
        roles.save(welfareOfficer);

        Role graduationOfficer = roles.findById("GRADUATION_OFFICER")
            .orElseGet(() -> roles.save(new Role("GRADUATION_OFFICER", "Graduation candidate and ceremony coordination")));
        graduationOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "graduation:read", "graduation:manage", "student:read")));
        roles.save(graduationOfficer);

        Role alumniRelationsOfficer = roles.findById("ALUMNI_RELATIONS_OFFICER")
            .orElseGet(() -> roles.save(new Role("ALUMNI_RELATIONS_OFFICER", "Alumni profiles and engagement coordination")));
        alumniRelationsOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "graduation:read", "graduation:alumni:manage", "student:read")));
        roles.save(alumniRelationsOfficer);

        Role qualityAssuranceOfficer = roles.findById("QUALITY_ASSURANCE_OFFICER")
            .orElseGet(() -> roles.save(new Role("QUALITY_ASSURANCE_OFFICER", "Quality evaluation, review, and improvement coordination")));
        qualityAssuranceOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "quality:read", "quality:manage", "quality:review", "quality:publish",
            "academic:read", "student:read", "staff:read")));
        roles.save(qualityAssuranceOfficer);

        Role procurementOfficer = roles.findById("PROCUREMENT_OFFICER")
            .orElseGet(() -> roles.save(new Role("PROCUREMENT_OFFICER", "Procurement, inventory, and asset operations")));
        procurementOfficer.getPermissions().removeIf(permission -> permission.getCode().equals("procurement:approve"));
        procurementOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "procurement:read", "procurement:manage", "procurement:receive",
            "procurement:stock", "procurement:assets", "institution:read", "academic:read",
            "staff:read", "reports:read")));
        roles.save(procurementOfficer);

        Role procurementApprover = roles.findById("PROCUREMENT_APPROVER")
            .orElseGet(() -> roles.save(new Role("PROCUREMENT_APPROVER", "Procurement requisition approver")));
        procurementApprover.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("procurement:read", "procurement:approve")));
        roles.save(procurementApprover);

        Role accommodationOfficer = roles.findById("ACCOMMODATION_OFFICER")
            .orElseGet(() -> roles.save(new Role("ACCOMMODATION_OFFICER", "Residence inventory, allocations, and maintenance")));
        accommodationOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "accommodation:read", "accommodation:write", "accommodation:manage", "student:read", "academic:read")));
        roles.save(accommodationOfficer);

        Role parentSponsor = roles.findById("PARENT_SPONSOR")
            .orElseGet(() -> roles.save(new Role("PARENT_SPONSOR", "Read students who have explicitly consented to share with this sponsor")));
        parentSponsor.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("student:sponsor:self:read")));
        roles.save(parentSponsor);

        Role auditor = roles.findById("AUDITOR")
            .orElseGet(() -> roles.save(new Role("AUDITOR", "Read-only audit and compliance review")));
        auditor.getPermissions().addAll(permissions.findAllById(java.util.List.of("audit:read", "reports:read")));
        roles.save(auditor);

        Role admissionsOfficer = roles.findById("ADMISSIONS_OFFICER")
            .orElseGet(() -> roles.save(new Role("ADMISSIONS_OFFICER", "Admissions processing and review")));
        admissionsOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "admissions:read", "admissions:review", "admissions:documents:verify",
            "admissions:offer", "admissions:matriculate", "admissions:report"
        )));
        roles.save(admissionsOfficer);

        Role librarian = roles.findById("LIBRARIAN")
            .orElseGet(() -> roles.save(new Role("LIBRARIAN", "Library catalogue and circulation")));
        librarian.getPermissions().addAll(permissions.findAllById(java.util.List.of("library:read", "library:write")));
        roles.save(librarian);

        Role documentOfficer = roles.findById("DOCUMENT_OFFICER")
            .orElseGet(() -> roles.save(new Role("DOCUMENT_OFFICER", "Official document templates and issuance")));
        documentOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of("documents:read", "documents:write")));
        roles.save(documentOfficer);

        Role documentTemplateApprover = roles.findById("DOCUMENT_TEMPLATE_APPROVER")
            .orElseGet(() -> roles.save(new Role("DOCUMENT_TEMPLATE_APPROVER", "Approve official document templates")));
        documentTemplateApprover.getPermissions().addAll(
            permissions.findAllById(java.util.List.of("documents:read", "documents:approve")));
        roles.save(documentTemplateApprover);

        Role lifecycleApprover = roles.findById("STUDENT_LIFECYCLE_APPROVER")
            .orElseGet(() -> roles.save(new Role("STUDENT_LIFECYCLE_APPROVER", "Student lifecycle approvals")));
        lifecycleApprover.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("student:read", "student:lifecycle:approve", "academic:read")));
        roles.save(lifecycleApprover);

        Role studentRegistrar = roles.findById("STUDENT_REGISTRAR")
            .orElseGet(() -> roles.save(new Role("STUDENT_REGISTRAR", "Student records, central registration, and lifecycle requests")));
        studentRegistrar.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("student:read", "student:write", "student:account:link",
                "student:sponsor:manage", "academic:read", "admissions:central-registration")));
        roles.save(studentRegistrar);

        Role studentDocumentVerifier = roles.findById("STUDENT_DOCUMENT_VERIFIER")
            .orElseGet(() -> roles.save(new Role("STUDENT_DOCUMENT_VERIFIER", "Student document verification")));
        studentDocumentVerifier.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("student:read", "student:documents:verify")));
        roles.save(studentDocumentVerifier);

        Role humanResources = roles.findById("HUMAN_RESOURCES_OFFICER")
            .orElseGet(() -> roles.save(new Role("HUMAN_RESOURCES_OFFICER", "Human resources staff administration")));
        humanResources.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("staff:read", "staff:write", "user:read", "user:write")));
        roles.save(humanResources);

        Role communicationsOfficer = roles.findById("COMMUNICATIONS_OFFICER")
            .orElseGet(() -> roles.save(new Role("COMMUNICATIONS_OFFICER", "Institutional communications")));
        communicationsOfficer.getPermissions().removeIf(permission -> permission.getCode().equals("communications:approve"));
        communicationsOfficer.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("communications:read", "communications:write")));
        roles.save(communicationsOfficer);

        Role communicationsApprover = roles.findById("COMMUNICATIONS_APPROVER")
            .orElseGet(() -> roles.save(new Role("COMMUNICATIONS_APPROVER", "Institutional communication approver")));
        communicationsApprover.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("communications:read", "communications:approve")));
        roles.save(communicationsApprover);

        Role financeOfficer = roles.findById("FINANCE_OFFICER")
            .orElseGet(() -> roles.save(new Role("FINANCE_OFFICER", "Finance and student accounts")));
        financeOfficer.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("finance:read", "finance:write", "scholarships:read")));
        roles.save(financeOfficer);

        Role financeController = roles.findById("FINANCE_CONTROLLER")
            .orElseGet(() -> roles.save(new Role("FINANCE_CONTROLLER", "Financial approvals and oversight")));
        financeController.getPermissions().addAll(permissions.findAllById(java.util.List.of("finance:read", "finance:approve")));
        roles.save(financeController);

        Role scholarshipOfficer = roles.findById("SCHOLARSHIP_OFFICER")
            .orElseGet(() -> roles.save(new Role("SCHOLARSHIP_OFFICER", "Scholarship programs, applications, awards, and sponsor allocations")));
        scholarshipOfficer.getPermissions().removeIf(permission -> permission.getCode().equals("scholarships:approve"));
        scholarshipOfficer.getPermissions().addAll(permissions.findAllById(java.util.List.of(
            "scholarships:read", "scholarships:write", "student:read", "academic:read")));
        roles.save(scholarshipOfficer);

        Role scholarshipApprover = roles.findById("SCHOLARSHIP_APPROVER")
            .orElseGet(() -> roles.save(new Role("SCHOLARSHIP_APPROVER", "Scholarship application approver")));
        scholarshipApprover.getPermissions().addAll(permissions.findAllById(
            java.util.List.of("scholarships:read", "scholarships:approve", "student:read")));
        roles.save(scholarshipApprover);

        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            if (!users.existsByRoles_Name("SUPER_ADMINISTRATOR")) {
                throw new IllegalStateException("No Super Administrator exists. Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD before starting the backend.");
            }
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException("Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to provision the Super Administrator");
        }
        Institution institution = institutions.findByCodeIgnoreCase("MMI").orElseGet(() -> {
            if (institutions.count() > 0) {
                throw new IllegalStateException("The initial MMI institution is missing from this database");
            }
            return institutions.save(new Institution("Peculiar Metropolitan Institute", "MMI",
                "Africa/Kampala", "UGX"));
        });
        var existingAdmin = users.findByEmailIgnoreCase(adminEmail.trim());
        UserAccount admin = existingAdmin.orElseGet(() -> new UserAccount(adminEmail.trim().toLowerCase(),
            passwordEncoder.encode(adminPassword), "System", "Administrator", institution.getId()));
        if (resetAdminPassword && existingAdmin.isPresent()) {
            admin.changePassword(passwordEncoder.encode(adminPassword));
        }
        admin.assignInstitutionId(institution.getId());
        admin.getRoles().add(administrator);
        users.save(admin);
    }
}
