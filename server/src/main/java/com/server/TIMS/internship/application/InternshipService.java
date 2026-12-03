package com.server.TIMS.internship.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.internship.api.InternshipDtos;
import com.server.TIMS.internship.domain.InternshipHost;
import com.server.TIMS.internship.domain.InternshipLogbookEntry;
import com.server.TIMS.internship.domain.InternshipPlacement;
import com.server.TIMS.internship.domain.InternshipPlacementStatus;
import com.server.TIMS.internship.domain.LogbookStatus;
import com.server.TIMS.internship.domain.ResearchMilestone;
import com.server.TIMS.internship.domain.ResearchMilestoneStatus;
import com.server.TIMS.internship.domain.ResearchProject;
import com.server.TIMS.internship.domain.ResearchProjectStatus;
import com.server.TIMS.internship.repository.InternshipHostRepository;
import com.server.TIMS.internship.repository.InternshipLogbookEntryRepository;
import com.server.TIMS.internship.repository.InternshipPlacementRepository;
import com.server.TIMS.internship.repository.ResearchMilestoneRepository;
import com.server.TIMS.internship.repository.ResearchProjectRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InternshipService {
    private final InternshipHostRepository hosts;
    private final InternshipPlacementRepository placements;
    private final InternshipLogbookEntryRepository logbook;
    private final ResearchProjectRepository projects;
    private final ResearchMilestoneRepository milestones;
    private final StudentRepository students;
    private final AcademicPeriodRepository periods;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository users;
    private final CurrentStudentProvider currentStudent;
    private final AuditService audit;

    public InternshipService(InternshipHostRepository hosts, InternshipPlacementRepository placements,
                             InternshipLogbookEntryRepository logbook, ResearchProjectRepository projects,
                             ResearchMilestoneRepository milestones, StudentRepository students,
                             AcademicPeriodRepository periods, StaffProfileRepository staffProfiles,
                             UserAccountRepository users, CurrentStudentProvider currentStudent, AuditService audit) {
        this.hosts = hosts;
        this.placements = placements;
        this.logbook = logbook;
        this.projects = projects;
        this.milestones = milestones;
        this.students = students;
        this.periods = periods;
        this.staffProfiles = staffProfiles;
        this.users = users;
        this.currentStudent = currentStudent;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public InternshipDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<InternshipPlacement> placementRows = placements.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        List<InternshipLogbookEntry> logbookRows = logbook.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId);
        List<ResearchProject> projectRows = projects.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        return new InternshipDtos.OverviewResponse(
            placementRows.stream().filter(row -> row.getStatus() == InternshipPlacementStatus.ACTIVE).count(),
            placementRows.stream().filter(row -> row.getStatus() == InternshipPlacementStatus.ACTIVE)
                .map(InternshipPlacement::getStudentId).distinct().count(),
            placementRows.stream().filter(row -> row.getStatus() == InternshipPlacementStatus.REQUESTED).count(),
            logbookRows.stream().filter(row -> row.getStatus() == LogbookStatus.SUBMITTED).count(),
            projectRows.stream().filter(row -> row.getStatus() == ResearchProjectStatus.SUBMITTED
                || row.getStatus() == ResearchProjectStatus.SUPERVISOR_REVIEW).count(),
            projectRows.stream().filter(row -> row.getStatus() == ResearchProjectStatus.ETHICS_REVIEW).count(),
            projectRows.stream().filter(row -> row.getStatus() == ResearchProjectStatus.IN_PROGRESS).count());
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.HostResponse> hosts(boolean activeOnly) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return hosts.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .filter(host -> !activeOnly || host.isActive()).map(this::hostResponse).toList();
    }

    @Transactional
    public InternshipDtos.HostResponse createHost(InternshipDtos.HostRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String code = request.code().trim().toUpperCase();
        if (hosts.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("Host organization code is already in use");
        }
        InternshipHost host = new InternshipHost(code, request.name().trim(), request.address().trim(),
            request.contactName().trim(), request.contactEmail().trim().toLowerCase(),
            clean(request.contactPhone()));
        host.update(host.getName(), host.getAddress(), host.getContactName(), host.getContactEmail(),
            host.getContactPhone(), request.active());
        host.assignInstitutionId(institutionId);
        hosts.save(host);
        audit.record(actorId, "CREATE", "INTERNSHIP_HOST", host.getId().toString(),
            "Internship host " + code + " created");
        return hostResponse(host);
    }

    @Transactional
    public InternshipDtos.HostResponse updateHost(UUID hostId, InternshipDtos.HostRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipHost host = hosts.findByIdAndInstitutionIdForUpdate(hostId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship host not found"));
        if (!host.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Host organization code cannot be changed");
        }
        host.update(request.name().trim(), request.address().trim(), request.contactName().trim(),
            request.contactEmail().trim().toLowerCase(), clean(request.contactPhone()), request.active());
        audit.record(actorId, "UPDATE", "INTERNSHIP_HOST", hostId.toString(), "Internship host details updated");
        return hostResponse(host);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.SupervisorOption> supervisors() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return supervisorOptions(institutionId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.AcademicPeriodOption> activePeriods() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return periodOptions(periods.findAllByInstitutionIdAndActiveTrue(institutionId));
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.HostResponse> studentHosts() {
        return hosts(true);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.AcademicPeriodOption> studentPeriods() {
        return activePeriods();
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.PlacementResponse> placements() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<InternshipPlacement> rows = visiblePlacements(institutionId);
        return placementResponses(rows, institutionId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse createPlacement(InternshipDtos.PlacementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = activeStudent(request.studentId(), institutionId);
        AcademicPeriod period = activePeriod(request.academicPeriodId(), institutionId);
        InternshipHost host = activeHost(request.hostId(), institutionId);
        validateDates(request.startsOn(), request.endsOn());
        return createPlacement(student, period, host, request.position(), request.learningObjectives(),
            request.startsOn(), request.endsOn(), clean(request.industrySupervisorName()),
            clean(request.industrySupervisorEmail()), institutionId, actorId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse createStudentPlacement(InternshipDtos.StudentPlacementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student linked = currentStudent.currentStudent();
        Student student = activeStudent(linked.getId(), institutionId);
        AcademicPeriod period = activePeriod(request.academicPeriodId(), institutionId);
        InternshipHost host = activeHost(request.hostId(), institutionId);
        validateDates(request.startsOn(), request.endsOn());
        return createPlacement(student, period, host, request.position(), request.learningObjectives(),
            request.startsOn(), request.endsOn(), null, null, institutionId, actorId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.PlacementResponse> studentPlacements() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return placementResponses(placements.findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
            institutionId, student.getId()), institutionId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse updatePlacement(UUID placementId,
        InternshipDtos.PlacementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        if (!placement.getStudentId().equals(request.studentId())
            || !placement.getAcademicPeriodId().equals(request.academicPeriodId())) {
            throw new IllegalArgumentException("Student and academic period cannot be changed after submission");
        }
        if (placement.getStatus() != InternshipPlacementStatus.REQUESTED
            && placement.getStatus() != InternshipPlacementStatus.MATCHED) {
            throw new IllegalArgumentException("Only requested or matched placements can be edited");
        }
        activeStudent(request.studentId(), institutionId);
        activePeriod(request.academicPeriodId(), institutionId);
        InternshipHost host = activeHost(request.hostId(), institutionId);
        validateDates(request.startsOn(), request.endsOn());
        placement.update(host.getId(), request.position().trim(), request.learningObjectives().trim(),
            request.startsOn(), request.endsOn(), clean(request.industrySupervisorName()),
            clean(request.industrySupervisorEmail()));
        audit.record(actorId, "UPDATE", "INTERNSHIP_PLACEMENT", placementId.toString(),
            "Placement details updated");
        return placementDetails(placement, institutionId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse assignPlacementSupervisor(UUID placementId,
        InternshipDtos.SupervisorRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        requireActiveSupervisor(request.supervisorId(), institutionId);
        placement.assignSupervisor(request.supervisorId());
        if (placement.getStatus() == InternshipPlacementStatus.REQUESTED) {
            placement.changeStatus(InternshipPlacementStatus.MATCHED);
        }
        audit.record(actorId, "ASSIGN_SUPERVISOR", "INTERNSHIP_PLACEMENT", placementId.toString(),
            "Faculty supervisor assigned");
        return placementDetails(placement, institutionId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse decidePlacement(UUID placementId,
        InternshipDtos.PlacementDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        if (!canManage() && !actorId.equals(placement.getFacultySupervisorId())) {
            throw new AccessDeniedException("Only the assigned supervisor or an internship coordinator can review this placement");
        }
        placement.decide(request.status(), request.decisionNote().trim(), actorId);
        audit.record(actorId, request.status().name(), "INTERNSHIP_PLACEMENT", placementId.toString(),
            request.decisionNote().trim());
        return placementDetails(placement, institutionId);
    }

    @Transactional
    public InternshipDtos.PlacementResponse changePlacementStatus(UUID placementId,
        InternshipDtos.PlacementStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        placement.changeStatus(request.status());
        audit.record(actorId, request.status().name(), "INTERNSHIP_PLACEMENT", placementId.toString(),
            "Placement status changed");
        return placementDetails(placement, institutionId);
    }

    @Transactional
    public void withdrawStudentPlacement(UUID placementId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        placement.withdraw();
        audit.record(actorId, "WITHDRAW", "INTERNSHIP_PLACEMENT", placementId.toString(),
            "Student withdrew placement request " + placement.getReference());
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.LogbookResponse> logbook(UUID placementId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        InternshipPlacement placement = requireVisiblePlacement(placementId, institutionId);
        return logbookResponses(logbook.findAllByInstitutionIdAndPlacementIdOrderByWorkDateDesc(
            institutionId, placement.getId()), institutionId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.LogbookResponse> logbooks() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Set<UUID> visiblePlacementIds = visiblePlacements(institutionId).stream()
            .map(InternshipPlacement::getId).collect(Collectors.toSet());
        return logbookResponses(logbook.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .filter(entry -> visiblePlacementIds.contains(entry.getPlacementId())).toList(), institutionId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.LogbookResponse> studentLogbook(UUID placementId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        InternshipPlacement placement = placements.findByIdAndInstitutionId(placementId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        return logbookResponses(logbook.findAllByInstitutionIdAndPlacementIdOrderByWorkDateDesc(
            institutionId, placement.getId()), institutionId);
    }

    @Transactional
    public InternshipDtos.LogbookResponse createLogbookEntry(UUID placementId, InternshipDtos.LogbookRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        InternshipPlacement placement = placements.findByIdAndInstitutionIdForUpdate(placementId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        if (placement.getStatus() != InternshipPlacementStatus.ACTIVE) {
            throw new IllegalArgumentException("Logbook entries can only be submitted for active placements");
        }
        validateLogbookDate(placement, request.workDate());
        InternshipLogbookEntry entry = new InternshipLogbookEntry(placement.getId(), student.getId(),
            request.workDate(), request.activitySummary().trim(), request.learningOutcomes().trim(), request.hours());
        entry.assignInstitutionId(institutionId);
        logbook.save(entry);
        audit.record(actorId, "SUBMIT", "INTERNSHIP_LOGBOOK", entry.getId().toString(),
            "Student submitted an internship logbook entry");
        return logbookResponse(entry, student);
    }

    @Transactional
    public InternshipDtos.LogbookResponse resubmitLogbookEntry(UUID entryId, InternshipDtos.LogbookRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        InternshipLogbookEntry entry = logbook.findByIdAndInstitutionIdForUpdate(entryId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Logbook entry not found"));
        InternshipPlacement placement = placements.findByIdAndInstitutionId(entry.getPlacementId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Logbook placement is missing from this institution"));
        validateLogbookDate(placement, request.workDate());
        entry.resubmit(request.workDate(), request.activitySummary().trim(),
            request.learningOutcomes().trim(), request.hours());
        audit.record(actorId, "RESUBMIT", "INTERNSHIP_LOGBOOK", entryId.toString(),
            "Student resubmitted a logbook entry after requested revisions");
        return logbookResponse(entry, student);
    }

    @Transactional
    public InternshipDtos.LogbookResponse reviewLogbookEntry(UUID entryId,
        InternshipDtos.LogbookReviewRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InternshipLogbookEntry entry = logbook.findByIdAndInstitutionIdForUpdate(entryId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Logbook entry not found"));
        InternshipPlacement placement = requireVisiblePlacement(entry.getPlacementId(), institutionId);
        if (!canManage() && !actorId.equals(placement.getFacultySupervisorId())) {
            throw new AccessDeniedException("Only the assigned faculty supervisor can review this logbook");
        }
        entry.review(request.status(), request.reviewNote().trim(), actorId);
        audit.record(actorId, request.status().name(), "INTERNSHIP_LOGBOOK", entryId.toString(),
            request.reviewNote().trim());
        Student student = students.findByIdAndInstitutionId(entry.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Logbook student is missing from this institution"));
        return logbookResponse(entry, student);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.ResearchProjectResponse> researchProjects() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return researchProjectResponses(visibleProjects(institutionId), institutionId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.ResearchProjectResponse> studentResearchProjects() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return researchProjectResponses(projects.findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
            institutionId, student.getId()), institutionId);
    }

    @Transactional
    public InternshipDtos.ResearchProjectResponse createResearchProject(
        InternshipDtos.ResearchProjectRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        activeStudent(student.getId(), institutionId);
        AcademicPeriod period = activePeriod(request.academicPeriodId(), institutionId);
        String proposalUrl = optionalHttpsUrl(request.proposalUrl());
        String reference = "RES-" + LocalDate.now().getYear() + "-"
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        ResearchProject project = new ResearchProject(reference, student.getId(), period.getId(),
            request.title().trim(), request.abstractText().trim(), proposalUrl, request.ethicsRequired());
        project.assignInstitutionId(institutionId);
        projects.save(project);
        audit.record(actorId, "SUBMIT", "RESEARCH_PROJECT", project.getId().toString(),
            "Research proposal " + reference + " submitted");
        return researchProjectDetails(project, institutionId);
    }

    @Transactional
    public InternshipDtos.ResearchProjectResponse assignResearchSupervisor(UUID projectId,
        InternshipDtos.ResearchSupervisorRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchProject project = projects.findByIdAndInstitutionIdForUpdate(projectId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research project not found"));
        requireActiveSupervisor(request.supervisorId(), institutionId);
        project.assignSupervisor(request.supervisorId());
        audit.record(actorId, "ASSIGN_SUPERVISOR", "RESEARCH_PROJECT", projectId.toString(),
            "Research supervisor assigned");
        return researchProjectDetails(project, institutionId);
    }

    @Transactional
    public InternshipDtos.ResearchProjectResponse reviewResearchProject(UUID projectId,
        InternshipDtos.ResearchReviewRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchProject project = projects.findByIdAndInstitutionIdForUpdate(projectId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research project not found"));
        if (!canManage() && !actorId.equals(project.getSupervisorId())) {
            throw new AccessDeniedException("Only the assigned research supervisor can review this proposal");
        }
        project.review(request.status().name(), request.decisionNote().trim(), actorId);
        audit.record(actorId, request.status().name(), "RESEARCH_PROJECT", projectId.toString(),
            request.decisionNote().trim());
        return researchProjectDetails(project, institutionId);
    }

    @Transactional
    public InternshipDtos.ResearchProjectResponse decideEthics(UUID projectId,
        InternshipDtos.EthicsDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchProject project = projects.findByIdAndInstitutionIdForUpdate(projectId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research project not found"));
        project.decideEthics(request.status().name(), clean(request.ethicsReference()),
            request.decisionNote().trim(), actorId);
        audit.record(actorId, "ETHICS_" + request.status().name(), "RESEARCH_PROJECT", projectId.toString(),
            request.decisionNote().trim());
        return researchProjectDetails(project, institutionId);
    }

    @Transactional
    public InternshipDtos.ResearchProjectResponse changeResearchStatus(UUID projectId,
        InternshipDtos.ResearchStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchProject project = projects.findByIdAndInstitutionIdForUpdate(projectId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research project not found"));
        if (!canManage() && !actorId.equals(project.getSupervisorId())) {
            throw new AccessDeniedException("Only the assigned supervisor or coordinator can update project status");
        }
        project.changeStatus(request.status());
        audit.record(actorId, request.status().name(), "RESEARCH_PROJECT", projectId.toString(),
            "Research project status changed");
        return researchProjectDetails(project, institutionId);
    }

    @Transactional(readOnly = true)
    public List<InternshipDtos.ResearchMilestoneResponse> milestones(UUID projectId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireVisibleProject(projectId, institutionId);
        return milestoneResponses(milestones.findAllByInstitutionIdAndProjectIdOrderByDueOnAsc(
            institutionId, projectId));
    }

    @Transactional
    public InternshipDtos.ResearchMilestoneResponse createMilestone(UUID projectId,
        InternshipDtos.MilestoneRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchProject project = requireVisibleProject(projectId, institutionId);
        if (project.getStatus() != ResearchProjectStatus.APPROVED
            && project.getStatus() != ResearchProjectStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Milestones can only be created for approved research projects");
        }
        ResearchMilestone milestone = new ResearchMilestone(projectId, request.title().trim(),
            clean(request.description()), request.dueOn());
        milestone.update(request.title().trim(), clean(request.description()), request.dueOn(), request.status());
        milestone.assignInstitutionId(institutionId);
        milestones.save(milestone);
        audit.record(actorId, "CREATE", "RESEARCH_MILESTONE", milestone.getId().toString(),
            "Research project milestone created");
        return milestoneResponse(milestone);
    }

    @Transactional
    public InternshipDtos.ResearchMilestoneResponse updateMilestone(UUID milestoneId,
        InternshipDtos.MilestoneRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResearchMilestone milestone = milestones.findByIdAndInstitutionIdForUpdate(milestoneId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research milestone not found"));
        ResearchProject project = requireVisibleProject(milestone.getProjectId(), institutionId);
        if (project.getStatus() == ResearchProjectStatus.COMPLETED
            || project.getStatus() == ResearchProjectStatus.REJECTED) {
            throw new IllegalArgumentException("Milestones for closed research projects cannot be changed");
        }
        milestone.update(request.title().trim(), clean(request.description()), request.dueOn(), request.status());
        audit.record(actorId, request.status().name(), "RESEARCH_MILESTONE", milestoneId.toString(),
            "Research milestone updated");
        return milestoneResponse(milestone);
    }

    private InternshipDtos.PlacementResponse createPlacement(Student student, AcademicPeriod period,
        InternshipHost host, String position, String objectives, LocalDate startsOn, LocalDate endsOn,
        String industrySupervisorName, String industrySupervisorEmail, UUID institutionId, UUID actorId) {
        if (placements.existsByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, student.getId(), period.getId())) {
            throw new IllegalArgumentException("Student already has a placement request for this academic period");
        }
        String reference = "INT-" + LocalDate.now().getYear() + "-"
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        InternshipPlacement placement = new InternshipPlacement(reference, student.getId(), period.getId(),
            host.getId(), position.trim(), objectives.trim(), startsOn, endsOn);
        if (industrySupervisorName != null || industrySupervisorEmail != null) {
            placement.update(host.getId(), position.trim(), objectives.trim(), startsOn, endsOn,
                industrySupervisorName, industrySupervisorEmail);
        }
        placement.assignInstitutionId(institutionId);
        placements.save(placement);
        audit.record(actorId, "SUBMIT", "INTERNSHIP_PLACEMENT", placement.getId().toString(),
            "Internship placement request " + reference + " submitted");
        return placementResponse(placement, student, period, host, null, 0, 0);
    }

    private List<InternshipPlacement> visiblePlacements(UUID institutionId) {
        if (canManage()) return placements.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        if (hasAuthority("internship:supervise")) {
            return placements.findAllByInstitutionIdAndFacultySupervisorIdOrderByCreatedAtDesc(
                institutionId, actorId());
        }
        throw new AccessDeniedException("Internship placement access is not available");
    }

    private List<ResearchProject> visibleProjects(UUID institutionId) {
        if (canManage() || hasAuthority("internship:ethics")) {
            return projects.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        }
        if (hasAuthority("internship:supervise")) {
            return projects.findAllByInstitutionIdAndSupervisorIdOrderByCreatedAtDesc(institutionId, actorId());
        }
        throw new AccessDeniedException("Research project access is not available");
    }

    private InternshipPlacement requireVisiblePlacement(UUID placementId, UUID institutionId) {
        InternshipPlacement placement = placements.findByIdAndInstitutionId(placementId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Internship placement not found"));
        if (!canManage() && !actorId().equals(placement.getFacultySupervisorId())) {
            throw new AccessDeniedException("Only the assigned faculty supervisor can access placement review records");
        }
        return placement;
    }

    private ResearchProject requireVisibleProject(UUID projectId, UUID institutionId) {
        ResearchProject project = projects.findByIdAndInstitutionId(projectId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Research project not found"));
        if (!canManage() && !hasAuthority("internship:ethics")
            && !actorId().equals(project.getSupervisorId())) {
            throw new AccessDeniedException("Only the assigned supervisor can access research project records");
        }
        return project;
    }

    private List<InternshipDtos.PlacementResponse> placementResponses(List<InternshipPlacement> rows,
        UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(InternshipPlacement::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<UUID, AcademicPeriod> periodById = periodMap(rows.stream()
            .map(InternshipPlacement::getAcademicPeriodId).toList(), institutionId);
        Map<UUID, InternshipHost> hostById = hostMap(rows.stream()
            .map(InternshipPlacement::getHostId).toList(), institutionId);
        Map<UUID, UserAccount> supervisorById = userMap(rows.stream()
            .map(InternshipPlacement::getFacultySupervisorId).filter(id -> id != null).toList(), institutionId);
        Map<UUID, Long> entryCounts = logbook.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .filter(entry -> rows.stream().anyMatch(placement -> placement.getId().equals(entry.getPlacementId())))
            .collect(Collectors.groupingBy(InternshipLogbookEntry::getPlacementId, Collectors.counting()));
        Map<UUID, Long> reviewedCounts = logbook.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .filter(entry -> entry.getStatus() == LogbookStatus.REVIEWED)
            .filter(entry -> rows.stream().anyMatch(placement -> placement.getId().equals(entry.getPlacementId())))
            .collect(Collectors.groupingBy(InternshipLogbookEntry::getPlacementId, Collectors.counting()));
        return rows.stream().map(row -> placementResponse(row,
            requireMapped(studentById, row.getStudentId(), "placement student"),
            requireMapped(periodById, row.getAcademicPeriodId(), "placement period"),
            requireMapped(hostById, row.getHostId(), "placement host"),
            row.getFacultySupervisorId() == null ? null : requireMapped(supervisorById,
                row.getFacultySupervisorId(), "faculty supervisor"),
            entryCounts.getOrDefault(row.getId(), 0L), reviewedCounts.getOrDefault(row.getId(), 0L))).toList();
    }

    private InternshipDtos.PlacementResponse placementDetails(InternshipPlacement placement, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(placement.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Placement student is missing from this institution"));
        AcademicPeriod period = requirePeriod(placement.getAcademicPeriodId(), institutionId);
        InternshipHost host = requireHost(placement.getHostId(), institutionId);
        UserAccount supervisor = placement.getFacultySupervisorId() == null ? null
            : users.findByIdAndInstitutionId(placement.getFacultySupervisorId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Placement supervisor is missing from this institution"));
        List<InternshipLogbookEntry> entries = logbook.findAllByInstitutionIdAndPlacementIdOrderByWorkDateDesc(
            institutionId, placement.getId());
        return placementResponse(placement, student, period, host, supervisor, entries.size(),
            entries.stream().filter(entry -> entry.getStatus() == LogbookStatus.REVIEWED).count());
    }

    private InternshipDtos.PlacementResponse placementResponse(InternshipPlacement placement, Student student,
        AcademicPeriod period, InternshipHost host, UserAccount supervisor, long entryCount, long reviewedCount) {
        return new InternshipDtos.PlacementResponse(placement.getId(), placement.getReference(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            period.getId(), period.getAcademicYear(), period.getSemester().name(), host.getId(), host.getName(),
            placement.getPosition(), placement.getLearningObjectives(), placement.getFacultySupervisorId(),
            supervisor == null ? null : fullName(supervisor), placement.getIndustrySupervisorName(),
            placement.getIndustrySupervisorEmail(), placement.getStartsOn(), placement.getEndsOn(),
            placement.getStatus(), placement.getDecisionNote(), placement.getCreatedAt(),
            placement.getReviewedAt(), entryCount, reviewedCount);
    }

    private List<InternshipDtos.LogbookResponse> logbookResponses(List<InternshipLogbookEntry> rows,
        UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(InternshipLogbookEntry::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        return rows.stream().map(entry -> logbookResponse(
            entry, requireMapped(studentById, entry.getStudentId(), "logbook student"))).toList();
    }

    private InternshipDtos.LogbookResponse logbookResponse(InternshipLogbookEntry entry, Student student) {
        return new InternshipDtos.LogbookResponse(entry.getId(), entry.getPlacementId(), student.getId(),
            student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(), entry.getWorkDate(),
            entry.getActivitySummary(), entry.getLearningOutcomes(), entry.getHours(), entry.getStatus(),
            entry.getSubmittedAt(), entry.getReviewNote(), entry.getReviewedAt());
    }

    private List<InternshipDtos.ResearchProjectResponse> researchProjectResponses(List<ResearchProject> rows,
        UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(ResearchProject::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<UUID, AcademicPeriod> periodById = periodMap(rows.stream()
            .map(ResearchProject::getAcademicPeriodId).toList(), institutionId);
        Map<UUID, UserAccount> supervisorById = userMap(rows.stream()
            .map(ResearchProject::getSupervisorId).filter(id -> id != null).toList(), institutionId);
        Set<UUID> projectIds = rows.stream().map(ResearchProject::getId).collect(Collectors.toSet());
        Map<UUID, List<ResearchMilestone>> milestoneByProject = projectIds.stream().collect(Collectors.toMap(
            Function.identity(), id -> milestones.findAllByInstitutionIdAndProjectIdOrderByDueOnAsc(institutionId, id)));
        return rows.stream().map(project -> researchProjectResponse(project,
            requireMapped(studentById, project.getStudentId(), "research student"),
            requireMapped(periodById, project.getAcademicPeriodId(), "research period"),
            project.getSupervisorId() == null ? null : requireMapped(supervisorById, project.getSupervisorId(),
                "research supervisor"), milestoneByProject.getOrDefault(project.getId(), List.of()))).toList();
    }

    private InternshipDtos.ResearchProjectResponse researchProjectDetails(ResearchProject project,
        UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(project.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Research student is missing from this institution"));
        AcademicPeriod period = requirePeriod(project.getAcademicPeriodId(), institutionId);
        UserAccount supervisor = project.getSupervisorId() == null ? null
            : users.findByIdAndInstitutionId(project.getSupervisorId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Research supervisor is missing from this institution"));
        return researchProjectResponse(project, student, period, supervisor,
            milestones.findAllByInstitutionIdAndProjectIdOrderByDueOnAsc(institutionId, project.getId()));
    }

    private InternshipDtos.ResearchProjectResponse researchProjectResponse(ResearchProject project, Student student,
        AcademicPeriod period, UserAccount supervisor, List<ResearchMilestone> projectMilestones) {
        return new InternshipDtos.ResearchProjectResponse(project.getId(), project.getReference(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            period.getId(), period.getAcademicYear(), period.getSemester().name(), project.getTitle(),
            project.getAbstractText(), project.getProposalUrl(), project.getSupervisorId(),
            supervisor == null ? null : fullName(supervisor), project.getStatus(), project.isEthicsRequired(),
            project.getEthicsReference(), project.getEthicsDecisionNote(), project.getCreatedAt(),
            project.getReviewedAt(), projectMilestones.size(),
            (int) projectMilestones.stream().filter(item -> item.getStatus() == ResearchMilestoneStatus.COMPLETED).count());
    }

    private List<InternshipDtos.ResearchMilestoneResponse> milestoneResponses(List<ResearchMilestone> rows) {
        return rows.stream().map(this::milestoneResponse).toList();
    }

    private InternshipDtos.ResearchMilestoneResponse milestoneResponse(ResearchMilestone milestone) {
        return new InternshipDtos.ResearchMilestoneResponse(milestone.getId(), milestone.getProjectId(),
            milestone.getTitle(), milestone.getDescription(), milestone.getDueOn(), milestone.getStatus(),
            milestone.getCompletedAt());
    }

    private InternshipDtos.HostResponse hostResponse(InternshipHost host) {
        return new InternshipDtos.HostResponse(host.getId(), host.getCode(), host.getName(), host.getAddress(),
            host.getContactName(), host.getContactEmail(), host.getContactPhone(), host.isActive());
    }

    private List<InternshipDtos.SupervisorOption> supervisorOptions(UUID institutionId) {
        List<StaffProfile> profiles = staffProfiles.findAllByInstitutionIdAndEmploymentStatusOrderByEmployeeNumberAsc(
            institutionId, StaffEmploymentStatus.ACTIVE);
        if (profiles.isEmpty()) return List.of();
        Map<UUID, UserAccount> accountById = userMap(profiles.stream().map(StaffProfile::getAccountId).toList(), institutionId);
        return profiles.stream().map(profile -> {
            UserAccount account = requireMapped(accountById, profile.getAccountId(), "staff account");
            if (!account.isActive()) return null;
            return new InternshipDtos.SupervisorOption(account.getId(), profile.getEmployeeNumber(),
                fullName(account), profile.getJobTitle(), profile.getDepartment());
        }).filter(option -> option != null).toList();
    }

    private List<InternshipDtos.AcademicPeriodOption> periodOptions(List<AcademicPeriod> rows) {
        return rows.stream().map(period -> new InternshipDtos.AcademicPeriodOption(period.getId(),
            period.getAcademicYear(), period.getSemester().name(), period.getStartsOn(), period.getEndsOn())).toList();
    }

    private Map<UUID, AcademicPeriod> periodMap(Collection<UUID> ids, UUID institutionId) {
        return periods.findAllByInstitutionId(institutionId).stream().filter(period -> ids.contains(period.getId()))
            .collect(Collectors.toMap(AcademicPeriod::getId, Function.identity()));
    }

    private Map<UUID, InternshipHost> hostMap(Collection<UUID> ids, UUID institutionId) {
        return hosts.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .filter(host -> ids.contains(host.getId())).collect(Collectors.toMap(InternshipHost::getId, Function.identity()));
    }

    private Map<UUID, UserAccount> userMap(Collection<UUID> ids, UUID institutionId) {
        if (ids.isEmpty()) return Map.of();
        return users.findAllByInstitutionIdAndIdIn(institutionId, ids).stream()
            .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
    }

    private Student activeStudent(UUID studentId, UUID institutionId) {
        return students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .filter(student -> student.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
    }

    private AcademicPeriod activePeriod(UUID periodId, UUID institutionId) {
        return periods.findByIdAndInstitutionId(periodId, institutionId).filter(AcademicPeriod::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active academic period not found"));
    }

    private AcademicPeriod requirePeriod(UUID periodId, UUID institutionId) {
        return periods.findByIdAndInstitutionId(periodId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Academic period is missing from this institution"));
    }

    private InternshipHost activeHost(UUID hostId, UUID institutionId) {
        return hosts.findByIdAndInstitutionId(hostId, institutionId).filter(InternshipHost::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active internship host not found"));
    }

    private InternshipHost requireHost(UUID hostId, UUID institutionId) {
        return hosts.findByIdAndInstitutionId(hostId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Internship host is missing from this institution"));
    }

    private void requireActiveSupervisor(UUID supervisorId, UUID institutionId) {
        StaffProfile profile = staffProfiles.findByAccountIdAndInstitutionId(supervisorId, institutionId)
            .filter(row -> row.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active staff supervisor not found"));
        users.findByIdAndInstitutionId(supervisorId, institutionId)
            .filter(UserAccount::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Supervisor account is not active"));
    }

    private void validateDates(LocalDate startsOn, LocalDate endsOn) {
        if (endsOn.isBefore(startsOn)) {
            throw new IllegalArgumentException("Placement end date cannot be before its start date");
        }
    }

    private void validateLogbookDate(InternshipPlacement placement, LocalDate workDate) {
        if (workDate.isBefore(placement.getStartsOn()) || workDate.isAfter(placement.getEndsOn())) {
            throw new IllegalArgumentException("Logbook date must be within the placement dates");
        }
        if (workDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Logbook entries cannot be submitted for a future date");
        }
    }

    private String optionalHttpsUrl(String value) {
        String trimmed = clean(value);
        if (trimmed == null) return null;
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Proposal link must be a valid HTTPS URL", exception);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Proposal link must use HTTPS and cannot contain credentials");
        }
        return uri.toString();
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String fullName(UserAccount user) {
        return user.getFirstName() + " " + user.getLastName();
    }

    private <T> T requireMapped(Map<UUID, T> values, UUID id, String label) {
        T value = values.get(id);
        if (value == null) throw new IllegalStateException("Internship " + label + " is missing from this institution");
        return value;
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }

    private boolean hasAuthority(String authority) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(granted -> granted.getAuthority().equals(authority));
    }

    private boolean canManage() {
        return hasAuthority("internship:manage");
    }
}
