package com.server.TIMS.governance.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.domain.AcademicAdvisingCase;
import com.server.TIMS.governance.domain.AcademicPartnership;
import com.server.TIMS.governance.domain.AcademicRiskRegister;
import com.server.TIMS.governance.domain.AcademicWorkPlan;
import com.server.TIMS.governance.domain.AuthorityDelegation;
import com.server.TIMS.governance.domain.CourseCoverageRecord;
import com.server.TIMS.governance.domain.GovernanceMeeting;
import com.server.TIMS.governance.domain.GovernanceResolution;
import com.server.TIMS.governance.domain.ProgrammeAccreditation;
import com.server.TIMS.governance.domain.ProjectDefenceSchedule;
import com.server.TIMS.governance.domain.ReportingRelationship;
import com.server.TIMS.governance.domain.ResearchFundingRequest;
import com.server.TIMS.governance.domain.ResearchPublication;
import com.server.TIMS.governance.domain.StaffDevelopmentRecord;
import com.server.TIMS.governance.domain.UnitResourceRequest;
import com.server.TIMS.governance.repository.AcademicAdvisingCaseRepository;
import com.server.TIMS.governance.repository.AcademicPartnershipRepository;
import com.server.TIMS.governance.repository.AcademicRiskRegisterRepository;
import com.server.TIMS.governance.repository.AcademicWorkPlanRepository;
import com.server.TIMS.governance.repository.ApprovalInstanceRepository;
import com.server.TIMS.governance.repository.AuthorityDelegationRepository;
import com.server.TIMS.governance.repository.CourseCoverageRecordRepository;
import com.server.TIMS.governance.repository.GovernanceMeetingRepository;
import com.server.TIMS.governance.repository.GovernanceResolutionRepository;
import com.server.TIMS.governance.repository.ProgrammeAccreditationRepository;
import com.server.TIMS.governance.repository.ProjectDefenceScheduleRepository;
import com.server.TIMS.governance.repository.ReportingRelationshipRepository;
import com.server.TIMS.governance.repository.ResearchFundingRequestRepository;
import com.server.TIMS.governance.repository.ResearchPublicationRepository;
import com.server.TIMS.governance.repository.StaffDevelopmentRecordRepository;
import com.server.TIMS.governance.repository.UnitResourceRequestRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class GovernanceService {
    private final EntityManager entityManager;
    private final OrganisationalScopeService scopeService;
    private final AcademicUnitRepository academicUnits;
    private final ProgrammeRepository programmes;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository users;
    private final ReportingRelationshipRepository reportingRelationships;
    private final AuthorityDelegationRepository delegations;
    private final CourseCoverageRecordRepository coverageRecords;
    private final GovernanceMeetingRepository meetings;
    private final GovernanceResolutionRepository resolutions;
    private final AcademicWorkPlanRepository workPlans;
    private final ProgrammeAccreditationRepository accreditations;
    private final StaffDevelopmentRecordRepository staffDevelopment;
    private final UnitResourceRequestRepository resourceRequests;
    private final AcademicRiskRegisterRepository riskRegisters;
    private final ApprovalInstanceRepository approvalInstances;
    private final AuditService audit;
    private AcademicPartnershipRepository partnerships;
    private ResearchPublicationRepository publications;
    private ResearchFundingRequestRepository researchFunding;
    private AcademicAdvisingCaseRepository advisingCases;
    private ProjectDefenceScheduleRepository defenceSchedules;
    private StudentRepository studentRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExtendedRepositories(
            AcademicPartnershipRepository partnerships,
            ResearchPublicationRepository publications,
            ResearchFundingRequestRepository researchFunding,
            AcademicAdvisingCaseRepository advisingCases,
            ProjectDefenceScheduleRepository defenceSchedules,
            StudentRepository studentRepository) {
        this.partnerships = partnerships;
        this.publications = publications;
        this.researchFunding = researchFunding;
        this.advisingCases = advisingCases;
        this.defenceSchedules = defenceSchedules;
        this.studentRepository = studentRepository;
    }

    public GovernanceService(
            EntityManager entityManager,
            OrganisationalScopeService scopeService,
            AcademicUnitRepository academicUnits,
            ProgrammeRepository programmes,
            StaffProfileRepository staffProfiles,
            UserAccountRepository users,
            ReportingRelationshipRepository reportingRelationships,
            AuthorityDelegationRepository delegations,
            CourseCoverageRecordRepository coverageRecords,
            GovernanceMeetingRepository meetings,
            GovernanceResolutionRepository resolutions,
            AcademicWorkPlanRepository workPlans,
            ProgrammeAccreditationRepository accreditations,
            StaffDevelopmentRecordRepository staffDevelopment,
            UnitResourceRequestRepository resourceRequests,
            AcademicRiskRegisterRepository riskRegisters,
            ApprovalInstanceRepository approvalInstances,
            AuditService audit) {
        this.entityManager = entityManager;
        this.scopeService = scopeService;
        this.academicUnits = academicUnits;
        this.programmes = programmes;
        this.staffProfiles = staffProfiles;
        this.users = users;
        this.reportingRelationships = reportingRelationships;
        this.delegations = delegations;
        this.coverageRecords = coverageRecords;
        this.meetings = meetings;
        this.resolutions = resolutions;
        this.workPlans = workPlans;
        this.accreditations = accreditations;
        this.staffDevelopment = staffDevelopment;
        this.resourceRequests = resourceRequests;
        this.riskRegisters = riskRegisters;
        this.approvalInstances = approvalInstances;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.DeanDashboardResponse deanDashboard(UUID unitId) {
        return deanDashboard(unitId, null, null, null, null);
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.DeanDashboardResponse deanDashboard(
            UUID unitId, UUID academicPeriodId, UUID departmentId, UUID programmeId, Integer academicLevel) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        List<AcademicUnit> allUnits = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
        AcademicUnit selectedUnit = resolveSelectedUnit(unitId, scope.deanUnits(), scope.accessibleUnits(), allUnits);
        if (selectedUnit != null) scopeService.assertCanAccessUnit(selectedUnit.getId());

        Set<UUID> scopedUnitIds = collectSubtreeIds(selectedUnit, allUnits, scope);
        List<AcademicUnit> deptUnits = allUnits.stream()
            .filter(u -> u.getType() == AcademicUnitType.DEPARTMENT && scopedUnitIds.contains(u.getId()))
            .filter(u -> departmentId == null || departmentId.equals(u.getId()))
            .toList();
        if (deptUnits.isEmpty() && selectedUnit != null && departmentId == null) {
            deptUnits = List.of(selectedUnit);
        }

        List<Programme> allProgrammes = programmes.findAllByInstitutionIdOrderByCodeAsc(institutionId).stream()
            .filter(p -> programmeId == null || programmeId.equals(p.getId()))
            .filter(p -> academicLevel == null || p.getDurationYears() >= academicLevel)
            .toList();
        List<StaffProfile> allStaff = staffProfiles.findAllByInstitutionIdOrderByEmployeeNumberAsc(institutionId);
        List<CourseCoverageRecord> allCoverage = coverageRecords.findAllByInstitutionIdOrderByPlannedDateAsc(institutionId);
        List<UnitResourceRequest> allResourceRequests = resourceRequests.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);

        List<GovernanceDtos.DepartmentComparisonRow> deptRows = new ArrayList<>();
        long totalStaff = 0;
        long totalStudents = 0;
        long totalProgrammes = 0;
        long totalOpenResReqs = 0;
        Set<UUID> departmentIds = deptUnits.stream().map(AcademicUnit::getId).collect(Collectors.toSet());
        List<Programme> scopedProgrammes = allProgrammes.stream()
            .filter(programme -> departmentIds.contains(programme.getDepartmentId()))
            .toList();
        Map<UUID, List<Programme>> programmesByDepartment = scopedProgrammes.stream()
            .collect(Collectors.groupingBy(Programme::getDepartmentId));
        List<UUID> scopedProgrammeIds = scopedProgrammes.stream().map(Programme::getId).toList();
        Map<UUID, Long> studentsByProgramme = countStudentsByProgrammes(institutionId, scopedProgrammeIds);
        Map<UUID, Long> offeringsByProgramme =
            countOfferingsByProgrammes(institutionId, scopedProgrammeIds, academicPeriodId);
        Map<UUID, Long> resultsByProgramme = countResultsByProgrammesAndStatuses(
            institutionId, scopedProgrammeIds, academicPeriodId, List.of("HOD_VERIFIED", "MODERATED"));

        for (AcademicUnit dept : deptUnits) {
            Set<UUID> deptSet = Set.of(dept.getId());
            long staffCount = allStaff.stream()
                .filter(s -> s.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE
                    && deptSet.contains(s.getPrimaryAcademicUnitId()))
                .count();
            List<UUID> deptProgrammeIds = programmesByDepartment.getOrDefault(dept.getId(), List.of()).stream()
                .map(Programme::getId).toList();
            long studentCount = sumCounts(studentsByProgramme, deptProgrammeIds);
            long offeringCount = sumCounts(offeringsByProgramme, deptProgrammeIds);
            long pendingResults = sumCounts(resultsByProgramme, deptProgrammeIds);

            List<CourseCoverageRecord> deptCoverage = allCoverage.stream()
                .filter(c -> dept.getId().equals(c.getAcademicUnitId())).toList();
            double coverageRate = deptCoverage.isEmpty() ? 100.0
                : (deptCoverage.stream().filter(c -> "COVERED".equals(c.getStatus())).count() * 100.0)
                    / deptCoverage.size();

            long openReqs = allResourceRequests.stream()
                .filter(r -> dept.getId().equals(r.getAcademicUnitId())
                    && !List.of("FINANCE_APPROVED", "REJECTED").contains(r.getStatus()))
                .count();

            totalStaff += staffCount;
            totalStudents += studentCount;
            totalProgrammes += deptProgrammeIds.size();
            totalOpenResReqs += openReqs;

            deptRows.add(new GovernanceDtos.DepartmentComparisonRow(
                dept.getId(), dept.getCode(), dept.getName(), staffCount, studentCount,
                deptProgrammeIds.size(), offeringCount, pendingResults,
                Math.round(coverageRate * 10.0) / 10.0, openReqs));
        }

        long pendingApprovals = approvalInstances.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId).stream()
            .filter(a -> "PENDING".equals(a.getStatus())
                && (a.getAcademicUnitId() == null || scopedUnitIds.contains(a.getAcademicUnitId())))
            .count();

        LocalDate horizon = LocalDate.now().plusDays(180);
        long expiringAccreditations = accreditations.findAllByInstitutionIdOrderByExpiresOnAsc(institutionId).stream()
            .filter(a -> (a.getAcademicUnitId() == null || scopedUnitIds.contains(a.getAcademicUnitId()))
                && (a.getExpiresOn() != null && !a.getExpiresOn().isAfter(horizon)
                    || "EXPIRED".equals(a.getStatus()) || "PENDING_RENEWAL".equals(a.getStatus())))
            .count();

        List<GovernanceDtos.WorkloadAlertRow> workloadAlerts = computeWorkloadAlerts(
            institutionId, scopedUnitIds, allUnits, allStaff);

        return new GovernanceDtos.DeanDashboardResponse(
            selectedUnit != null ? selectedUnit.getId() : null,
            selectedUnit != null ? selectedUnit.getName() : "All accessible schools",
            deptUnits.size(), totalStaff, totalStudents, totalProgrammes,
            pendingApprovals, totalOpenResReqs, expiringAccreditations, deptRows, workloadAlerts);
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.HodDashboardResponse hodDashboard(UUID unitId) {
        return hodDashboard(unitId, null, null, null);
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.HodDashboardResponse hodDashboard(
            UUID unitId, UUID academicPeriodId, UUID programmeId, Integer academicLevel) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        List<AcademicUnit> allUnits = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId);
        AcademicUnit selectedUnit = resolveSelectedUnit(unitId, scope.hodUnits(), scope.accessibleUnits(), allUnits);
        if (selectedUnit != null) scopeService.assertCanAccessUnit(selectedUnit.getId());

        Set<UUID> scopedUnitIds = selectedUnit != null ? Set.of(selectedUnit.getId()) : scopeService.accessibleUnitIdSet();
        List<StaffProfile> allStaff = staffProfiles.findAllByInstitutionIdOrderByEmployeeNumberAsc(institutionId);
        long lecturerCount = allStaff.stream()
            .filter(s -> s.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE
                && scopedUnitIds.contains(s.getPrimaryAcademicUnitId()))
            .count();

        List<UUID> progIds = programmes.findAllByInstitutionIdOrderByCodeAsc(institutionId).stream()
            .filter(p -> scopedUnitIds.contains(p.getDepartmentId()))
            .filter(p -> programmeId == null || programmeId.equals(p.getId()))
            .filter(p -> academicLevel == null || p.getDurationYears() >= academicLevel)
            .map(Programme::getId).toList();

        Map<UUID, Long> studentsByProgramme = countStudentsByProgrammes(institutionId, progIds);
        Map<UUID, Long> offeringsByProgramme = countOfferingsByProgrammes(institutionId, progIds, academicPeriodId);
        long studentCount = sumCounts(studentsByProgramme, progIds);
        long offeringCount = sumCounts(offeringsByProgramme, progIds);
        long pendingVerification = sumCounts(countResultsByProgrammesAndStatuses(
            institutionId, progIds, academicPeriodId, List.of("DRAFT", "SUBMITTED")), progIds);
        long returnedCount = sumCounts(countResultsByProgrammesAndStatuses(
            institutionId, progIds, academicPeriodId, List.of("RETURNED")), progIds);

        long openResReqs = resourceRequests.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(r -> scopedUnitIds.contains(r.getAcademicUnitId())
                && !List.of("FINANCE_APPROVED", "REJECTED").contains(r.getStatus()))
            .count();

        List<CourseCoverageRecord> deptCoverage = coverageRecords.findAllByInstitutionIdOrderByPlannedDateAsc(institutionId)
            .stream().filter(c -> c.getAcademicUnitId() != null && scopedUnitIds.contains(c.getAcademicUnitId())).toList();
        double coverageRate = deptCoverage.isEmpty() ? 100.0
            : Math.round(((deptCoverage.stream().filter(c -> "COVERED".equals(c.getStatus())).count() * 100.0)
                / deptCoverage.size()) * 10.0) / 10.0;

        List<GovernanceDtos.WorkloadAlertRow> workloads = computeWorkloadAlerts(
            institutionId, scopedUnitIds, allUnits, allStaff);

        return new GovernanceDtos.HodDashboardResponse(
            selectedUnit != null ? selectedUnit.getId() : null,
            selectedUnit != null ? selectedUnit.getName() : "All accessible departments",
            studentCount, lecturerCount, offeringCount, pendingVerification, returnedCount,
            openResReqs, coverageRate, workloads);
    }

    @Transactional(readOnly = true)
    public GovernanceDtos.DeanOfStudentsDashboardResponse deanOfStudentsDashboard(UUID campusId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<Object[]> campusRows = entityManager.createQuery("""
            select c.id, c.code, c.name from Campus c
            where c.institutionId = :institutionId and c.active = true order by c.code asc
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .getResultList();
        List<GovernanceDtos.CampusOption> campuses = campusRows.stream()
            .map(r -> new GovernanceDtos.CampusOption((UUID) r[0], String.valueOf(r[1]), String.valueOf(r[2])))
            .toList();

        List<GovernanceDtos.CampusStudentSummaryRow> breakdown = new ArrayList<>();
        String selectedCampusName = "All campuses";
        long totalStudents = 0;
        for (GovernanceDtos.CampusOption campus : campuses) {
            if (campusId != null && campusId.equals(campus.id())) selectedCampusName = campus.name();
            long count = entityManager.createQuery("""
                select count(s) from Student s where s.institutionId = :institutionId and s.campusId = :campusId
                """, Long.class)
                .setParameter("institutionId", institutionId)
                .setParameter("campusId", campus.id())
                .getSingleResult();
            breakdown.add(new GovernanceDtos.CampusStudentSummaryRow(campus.id(), campus.code(), campus.name(), count));
            if (campusId == null || campusId.equals(campus.id())) totalStudents += count;
        }
        if (campusId == null && campuses.isEmpty()) {
            totalStudents = entityManager.createQuery(
                "select count(s) from Student s where s.institutionId = :institutionId", Long.class)
                .setParameter("institutionId", institutionId).getSingleResult();
        }

        long openWelfareCases = entityManager.createQuery("""
            select count(w) from WelfareCase w
            where w.institutionId = :institutionId
              and w.status not in (com.server.TIMS.welfare.domain.WelfareCaseStatus.RESOLVED,
                                   com.server.TIMS.welfare.domain.WelfareCaseStatus.CLOSED)
            """, Long.class)
            .setParameter("institutionId", institutionId)
            .getSingleResult();

        long openAdvisingCases = advisingCases == null ? 0 : advisingCases.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId)
            .stream().filter(c -> !"RESOLVED".equals(c.getStatus())).count();

        long activeInternships = entityManager.createQuery("""
            select count(i) from InternshipPlacement i
            where i.institutionId = :institutionId
              and i.status in (com.server.TIMS.internship.domain.InternshipPlacementStatus.ACTIVE,
                               com.server.TIMS.internship.domain.InternshipPlacementStatus.APPROVED)
            """, Long.class)
            .setParameter("institutionId", institutionId)
            .getSingleResult();

        long pendingClearances = entityManager.createQuery("""
            select count(l) from LibraryClearance l
            where l.institutionId = :institutionId and l.status <> 'CLEARED'
            """, Long.class)
            .setParameter("institutionId", institutionId)
            .getSingleResult();

        List<Object[]> recentWelfare = entityManager.createQuery("""
            select w.id, w.reference, w.title, w.status from WelfareCase w
            where w.institutionId = :institutionId order by w.id desc
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setMaxResults(10)
            .getResultList();
        List<GovernanceDtos.WelfareCaseSummaryRow> welfareRows = recentWelfare.stream()
            .map(r -> new GovernanceDtos.WelfareCaseSummaryRow(
                (UUID) r[0], String.valueOf(r[1]), String.valueOf(r[2]), String.valueOf(r[3])))
            .toList();

        return new GovernanceDtos.DeanOfStudentsDashboardResponse(
            campusId, selectedCampusName, totalStudents, openWelfareCases, openAdvisingCases,
            activeInternships, pendingClearances, campuses, breakdown, welfareRows);
    }

    // --- Reporting Relationships & Delegations ---

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ReportingRelationshipResponse> listReportingRelationships() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return reportingRelationships.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(r -> new GovernanceDtos.ReportingRelationshipResponse(
                r.getId(), r.getSubordinateAccountId(), userName(institutionId, r.getSubordinateAccountId()),
                r.getSupervisorAccountId(), userName(institutionId, r.getSupervisorAccountId()),
                r.getAcademicUnitId(), r.getAcademicUnitId() != null && units.containsKey(r.getAcademicUnitId())
                    ? units.get(r.getAcademicUnitId()).getName() : null,
                r.getRelationshipType(), r.getStartsOn(), r.getEndsOn(), r.isActive(), r.getNotes()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ReportingRelationshipResponse createReportingRelationship(
            GovernanceDtos.ReportingRelationshipRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.subordinateAccountId().equals(request.supervisorAccountId())) {
            throw new IllegalArgumentException("Subordinate and supervisor cannot be the same account");
        }
        ReportingRelationship rel = new ReportingRelationship(
            request.subordinateAccountId(), request.supervisorAccountId(), request.academicUnitId(),
            request.relationshipType().trim().toUpperCase(), request.startsOn(), request.endsOn(), request.notes());
        rel.assignInstitutionId(institutionId);
        ReportingRelationship saved = reportingRelationships.save(rel);
        audit.record(scopeService.currentScope().accountId(), "CREATE_REPORTING_LINE",
            "REPORTING_RELATIONSHIP", saved.getId().toString(),
            "Configured reporting line " + saved.getRelationshipType());
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.ReportingRelationshipResponse(
            saved.getId(), saved.getSubordinateAccountId(), userName(institutionId, saved.getSubordinateAccountId()),
            saved.getSupervisorAccountId(), userName(institutionId, saved.getSupervisorAccountId()),
            saved.getAcademicUnitId(), saved.getAcademicUnitId() != null && units.containsKey(saved.getAcademicUnitId())
                ? units.get(saved.getAcademicUnitId()).getName() : null,
            saved.getRelationshipType(), saved.getStartsOn(), saved.getEndsOn(), saved.isActive(), saved.getNotes());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.AuthorityDelegationResponse> listDelegations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return delegations.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(d -> toDelegationResponse(d, institutionId, units))
            .toList();
    }

    @Transactional
    public GovernanceDtos.AuthorityDelegationResponse createDelegation(
            GovernanceDtos.AuthorityDelegationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = scopeService.currentScope().accountId();
        if (request.delegateAccountId().equals(actorId)) {
            throw new IllegalArgumentException("Cannot delegate authority to yourself");
        }
        if (request.endsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Delegation end date must be on or after start date");
        }
        scopeService.assertCanAccessUnit(request.academicUnitId());
        AuthorityDelegation delegation = new AuthorityDelegation(
            actorId, request.delegateAccountId(), request.academicUnitId(),
            request.scopeType().trim().toUpperCase(),
            String.join(",", request.permissions().stream().map(String::trim).toList()),
            request.reason().trim(), request.startsOn(), request.endsOn());
        delegation.assignInstitutionId(institutionId);
        AuthorityDelegation saved = delegations.save(delegation);
        audit.record(actorId, "CREATE_DELEGATION", "AUTHORITY_DELEGATION", saved.getId().toString(),
            "Delegated [" + saved.getPermissionsCsv() + "] to " + saved.getDelegateAccountId());
        return toDelegationResponse(saved, institutionId, unitMap(institutionId));
    }

    @Transactional
    public GovernanceDtos.AuthorityDelegationResponse revokeDelegation(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AuthorityDelegation delegation = delegations.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Delegation not found"));
        delegation.revoke();
        audit.record(scopeService.currentScope().accountId(), "REVOKE_DELEGATION",
            "AUTHORITY_DELEGATION", id.toString(), "Revoked delegation");
        return toDelegationResponse(delegation, institutionId, unitMap(institutionId));
    }

    // --- Course Coverage ---

    @Transactional(readOnly = true)
    public List<GovernanceDtos.CourseCoverageResponse> listCoverage(UUID unitId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (unitId != null) scopeService.assertCanAccessUnit(unitId);
        Set<UUID> allowed = scopeService.accessibleUnitIdSet();
        boolean unrestricted = scopeService.currentScope().unrestricted();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return coverageRecords.findAllByInstitutionIdOrderByPlannedDateAsc(institutionId).stream()
            .filter(c -> unitId != null ? unitId.equals(c.getAcademicUnitId())
                : (unrestricted || c.getAcademicUnitId() == null || allowed.contains(c.getAcademicUnitId())))
            .map(c -> new GovernanceDtos.CourseCoverageResponse(
                c.getId(), c.getOfferingId(), offeringLabel(institutionId, c.getOfferingId()),
                c.getAcademicUnitId(), c.getAcademicUnitId() != null && units.containsKey(c.getAcademicUnitId())
                    ? units.get(c.getAcademicUnitId()).getName() : null,
                c.getLecturerAccountId(), userName(institutionId, c.getLecturerAccountId()),
                c.getTopicTitle(), c.getPlannedDate(), c.getActualDate(), c.getStatus(),
                c.getDelayReason(), c.getNotes(), c.getUpdatedAt()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.CourseCoverageResponse createCoverage(GovernanceDtos.CourseCoverageRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        CourseCoverageRecord record = new CourseCoverageRecord(
            request.offeringId(), request.academicUnitId(), request.lecturerAccountId(),
            request.topicTitle().trim(), request.plannedDate(), request.notes());
        record.assignInstitutionId(institutionId);
        CourseCoverageRecord saved = coverageRecords.save(record);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.CourseCoverageResponse(
            saved.getId(), saved.getOfferingId(), offeringLabel(institutionId, saved.getOfferingId()),
            saved.getAcademicUnitId(), saved.getAcademicUnitId() != null && units.containsKey(saved.getAcademicUnitId())
                ? units.get(saved.getAcademicUnitId()).getName() : null,
            saved.getLecturerAccountId(), userName(institutionId, saved.getLecturerAccountId()),
            saved.getTopicTitle(), saved.getPlannedDate(), saved.getActualDate(), saved.getStatus(),
            saved.getDelayReason(), saved.getNotes(), saved.getUpdatedAt());
    }

    @Transactional
    public GovernanceDtos.CourseCoverageResponse updateCoverage(
            UUID id, GovernanceDtos.CourseCoverageUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseCoverageRecord record = coverageRecords.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course coverage record not found"));
        scopeService.assertCanAccessUnit(record.getAcademicUnitId());
        record.updateProgress(request.status().trim().toUpperCase(), request.actualDate(),
            request.delayReason(), request.notes());
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.CourseCoverageResponse(
            record.getId(), record.getOfferingId(), offeringLabel(institutionId, record.getOfferingId()),
            record.getAcademicUnitId(), record.getAcademicUnitId() != null && units.containsKey(record.getAcademicUnitId())
                ? units.get(record.getAcademicUnitId()).getName() : null,
            record.getLecturerAccountId(), userName(institutionId, record.getLecturerAccountId()),
            record.getTopicTitle(), record.getPlannedDate(), record.getActualDate(), record.getStatus(),
            record.getDelayReason(), record.getNotes(), record.getUpdatedAt());
    }

    // --- Meetings & Resolutions ---

    @Transactional(readOnly = true)
    public List<GovernanceDtos.GovernanceMeetingResponse> listMeetings(UUID unitId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (unitId != null) scopeService.assertCanAccessUnit(unitId);
        Set<UUID> allowed = scopeService.accessibleUnitIdSet();
        boolean unrestricted = scopeService.currentScope().unrestricted();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return meetings.findAllByInstitutionIdOrderByScheduledAtDesc(institutionId).stream()
            .filter(m -> unitId != null ? unitId.equals(m.getAcademicUnitId())
                : (unrestricted || allowed.contains(m.getAcademicUnitId())))
            .map(m -> toMeetingResponse(m, institutionId, units))
            .toList();
    }

    @Transactional
    public GovernanceDtos.GovernanceMeetingResponse createMeeting(GovernanceDtos.GovernanceMeetingRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        GovernanceMeeting meeting = new GovernanceMeeting(
            request.academicUnitId(), request.scopeLevel().trim().toUpperCase(), request.title().trim(),
            request.scheduledAt(), request.location(), request.agenda(), scopeService.currentScope().accountId());
        meeting.assignInstitutionId(institutionId);
        return toMeetingResponse(meetings.save(meeting), institutionId, unitMap(institutionId));
    }

    @Transactional
    public GovernanceDtos.GovernanceMeetingResponse recordMinutes(
            UUID meetingId, GovernanceDtos.GovernanceMeetingMinutesRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceMeeting meeting = meetings.findByIdAndInstitutionId(meetingId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Meeting not found"));
        scopeService.assertCanAccessUnit(meeting.getAcademicUnitId());
        meeting.recordMinutes(request.minutes(), request.attendanceSummary(), request.status().trim().toUpperCase());
        return toMeetingResponse(meeting, institutionId, unitMap(institutionId));
    }

    @Transactional
    public GovernanceDtos.GovernanceResolutionResponse addResolution(
            UUID meetingId, GovernanceDtos.GovernanceResolutionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceMeeting meeting = meetings.findByIdAndInstitutionId(meetingId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Meeting not found"));
        scopeService.assertCanAccessUnit(meeting.getAcademicUnitId());
        GovernanceResolution res = new GovernanceResolution(
            meeting.getId(), request.resolutionNumber().trim(), request.title().trim(),
            request.description(), request.assignedToAccountId(), request.dueOn());
        res.assignInstitutionId(institutionId);
        GovernanceResolution saved = resolutions.save(res);
        return toResolutionResponse(saved, institutionId);
    }

    @Transactional
    public GovernanceDtos.GovernanceResolutionResponse updateResolutionStatus(UUID resolutionId, String status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceResolution res = resolutions.findByIdAndInstitutionId(resolutionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Resolution not found"));
        res.updateStatus(status.trim().toUpperCase());
        return toResolutionResponse(res, institutionId);
    }

    // --- Work Plans, Accreditations, Staff Development, Resource Requests, Risks ---

    @Transactional(readOnly = true)
    public List<GovernanceDtos.AcademicWorkPlanResponse> listWorkPlans() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Set<UUID> allowed = scopeService.accessibleUnitIdSet();
        boolean unrestricted = scopeService.currentScope().unrestricted();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return workPlans.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(p -> unrestricted || allowed.contains(p.getAcademicUnitId()))
            .map(p -> new GovernanceDtos.AcademicWorkPlanResponse(
                p.getId(), p.getAcademicUnitId(),
                units.containsKey(p.getAcademicUnitId()) ? units.get(p.getAcademicUnitId()).getName() : "",
                p.getAcademicPeriodId(), p.getPlanType(), p.getTitle(), p.getObjectives(),
                p.getStatus(), p.getCreatedAt()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.AcademicWorkPlanResponse createWorkPlan(GovernanceDtos.AcademicWorkPlanRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        AcademicWorkPlan plan = new AcademicWorkPlan(
            request.academicUnitId(), request.academicPeriodId(), request.planType().trim().toUpperCase(),
            request.title().trim(), request.objectives().trim(), scopeService.currentScope().accountId());
        plan.assignInstitutionId(institutionId);
        AcademicWorkPlan saved = workPlans.save(plan);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.AcademicWorkPlanResponse(
            saved.getId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getAcademicPeriodId(), saved.getPlanType(), saved.getTitle(), saved.getObjectives(),
            saved.getStatus(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ProgrammeAccreditationResponse> listAccreditations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        Map<UUID, Programme> progMap = programmes.findAllByInstitutionIdOrderByCodeAsc(institutionId).stream()
            .collect(Collectors.toMap(Programme::getId, p -> p));
        return accreditations.findAllByInstitutionIdOrderByExpiresOnAsc(institutionId).stream()
            .map(a -> {
                Programme p = progMap.get(a.getProgrammeId());
                return new GovernanceDtos.ProgrammeAccreditationResponse(
                    a.getId(), a.getProgrammeId(), p != null ? p.getCode() + " · " + p.getName() : a.getProgrammeId().toString(),
                    a.getAcademicUnitId(), a.getAcademicUnitId() != null && units.containsKey(a.getAcademicUnitId())
                        ? units.get(a.getAcademicUnitId()).getName() : null,
                    a.getAccreditingBody(), a.getReferenceNumber(), a.getStatus(),
                    a.getAccreditedOn(), a.getExpiresOn(), a.getNextReviewOn(), a.getNotes(),
                    a.getRecommendations());
            })
            .toList();
    }

    @Transactional
    public GovernanceDtos.ProgrammeAccreditationResponse createAccreditation(
            GovernanceDtos.ProgrammeAccreditationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        ProgrammeAccreditation acc = new ProgrammeAccreditation(
            request.programmeId(), request.academicUnitId(), request.accreditingBody().trim(),
            request.referenceNumber(), request.status().trim().toUpperCase(),
            request.accreditedOn(), request.expiresOn(), request.nextReviewOn(), request.notes(),
            request.recommendations());
        acc.assignInstitutionId(institutionId);
        ProgrammeAccreditation saved = accreditations.save(acc);
        Programme p = programmes.findByIdAndInstitutionId(saved.getProgrammeId(), institutionId).orElse(null);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.ProgrammeAccreditationResponse(
            saved.getId(), saved.getProgrammeId(), p != null ? p.getCode() + " · " + p.getName() : saved.getProgrammeId().toString(),
            saved.getAcademicUnitId(), saved.getAcademicUnitId() != null && units.containsKey(saved.getAcademicUnitId())
                ? units.get(saved.getAcademicUnitId()).getName() : null,
            saved.getAccreditingBody(), saved.getReferenceNumber(), saved.getStatus(),
            saved.getAccreditedOn(), saved.getExpiresOn(), saved.getNextReviewOn(), saved.getNotes(),
            saved.getRecommendations());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.StaffDevelopmentResponse> listStaffDevelopment() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return staffDevelopment.findAllByInstitutionIdOrderByStartsOnDesc(institutionId).stream()
            .map(s -> new GovernanceDtos.StaffDevelopmentResponse(
                s.getId(), s.getAccountId(), userName(institutionId, s.getAccountId()),
                s.getAcademicUnitId(), s.getAcademicUnitId() != null && units.containsKey(s.getAcademicUnitId())
                    ? units.get(s.getAcademicUnitId()).getName() : null,
                s.getRecordType(), s.getTitle(), s.getProviderOrInstitution(),
                s.getStatus(), s.getStartsOn(), s.getCompletedOn(), s.getNotes()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.StaffDevelopmentResponse createStaffDevelopment(
            GovernanceDtos.StaffDevelopmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        StaffDevelopmentRecord rec = new StaffDevelopmentRecord(
            request.accountId(), request.academicUnitId(), request.recordType().trim().toUpperCase(),
            request.title().trim(), request.providerOrInstitution(), request.status().trim().toUpperCase(),
            request.startsOn(), request.completedOn(), request.notes());
        rec.assignInstitutionId(institutionId);
        StaffDevelopmentRecord saved = staffDevelopment.save(rec);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.StaffDevelopmentResponse(
            saved.getId(), saved.getAccountId(), userName(institutionId, saved.getAccountId()),
            saved.getAcademicUnitId(), saved.getAcademicUnitId() != null && units.containsKey(saved.getAcademicUnitId())
                ? units.get(saved.getAcademicUnitId()).getName() : null,
            saved.getRecordType(), saved.getTitle(), saved.getProviderOrInstitution(),
            saved.getStatus(), saved.getStartsOn(), saved.getCompletedOn(), saved.getNotes());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.UnitResourceRequestResponse> listResourceRequests() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Set<UUID> allowed = scopeService.accessibleUnitIdSet();
        boolean unrestricted = scopeService.currentScope().unrestricted();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return resourceRequests.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(r -> unrestricted || allowed.contains(r.getAcademicUnitId()))
            .map(r -> toResourceRequestResponse(r, institutionId, units))
            .toList();
    }

    @Transactional
    public GovernanceDtos.UnitResourceRequestResponse createResourceRequest(
            GovernanceDtos.UnitResourceRequestBody request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        UnitResourceRequest entity = new UnitResourceRequest(
            request.academicUnitId(), request.requestType().trim().toUpperCase(), request.title().trim(),
            request.justification().trim(), request.estimatedAmount(),
            request.currency() != null ? request.currency().trim().toUpperCase() : null,
            request.priority().trim().toUpperCase(), scopeService.currentScope().accountId());
        entity.assignInstitutionId(institutionId);
        return toResourceRequestResponse(resourceRequests.save(entity), institutionId, unitMap(institutionId));
    }

    @Transactional
    public GovernanceDtos.UnitResourceRequestResponse transitionResourceRequest(UUID id, String status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UnitResourceRequest entity = resourceRequests.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Resource request not found"));
        scopeService.assertCanAccessUnit(entity.getAcademicUnitId());
        entity.transitionTo(status.trim().toUpperCase());
        audit.record(scopeService.currentScope().accountId(), "RESOURCE_REQUEST_STATUS",
            "UNIT_RESOURCE_REQUEST", id.toString(), "Transitioned to " + entity.getStatus());
        return toResourceRequestResponse(entity, institutionId, unitMap(institutionId));
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.AcademicRiskResponse> listRisks() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Set<UUID> allowed = scopeService.accessibleUnitIdSet();
        boolean unrestricted = scopeService.currentScope().unrestricted();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return riskRegisters.findAllByInstitutionIdOrderByIdentifiedOnDesc(institutionId).stream()
            .filter(r -> unrestricted || allowed.contains(r.getAcademicUnitId()))
            .map(r -> new GovernanceDtos.AcademicRiskResponse(
                r.getId(), r.getAcademicUnitId(),
                units.containsKey(r.getAcademicUnitId()) ? units.get(r.getAcademicUnitId()).getName() : "",
                r.getTitle(), r.getCategory(), r.getSeverity(), r.getMitigationPlan(),
                r.getOwnerAccountId(), userName(institutionId, r.getOwnerAccountId()),
                r.getStatus(), r.getIdentifiedOn()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.AcademicRiskResponse createRisk(GovernanceDtos.AcademicRiskRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        AcademicRiskRegister risk = new AcademicRiskRegister(
            request.academicUnitId(), request.title().trim(), request.category().trim().toUpperCase(),
            request.severity().trim().toUpperCase(), request.mitigationPlan().trim(),
            request.ownerAccountId(), request.identifiedOn());
        risk.assignInstitutionId(institutionId);
        AcademicRiskRegister saved = riskRegisters.save(risk);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.AcademicRiskResponse(
            saved.getId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getTitle(), saved.getCategory(), saved.getSeverity(), saved.getMitigationPlan(),
            saved.getOwnerAccountId(), userName(institutionId, saved.getOwnerAccountId()),
            saved.getStatus(), saved.getIdentifiedOn());
    }

    @Transactional
    public GovernanceDtos.DelayedCoverageNotificationResult notifyDelayedCoverage() {
        return new GovernanceDtos.DelayedCoverageNotificationResult(
            notifyDelayedCoverageForCurrentTenant(scopeService.currentScope().accountId()));
    }

    @Transactional
    public int notifyDelayedCoverageForCurrentTenant(UUID actorId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LocalDate today = LocalDate.now();
        int flagged = 0;
        for (CourseCoverageRecord record : coverageRecords.findAllByInstitutionIdOrderByPlannedDateAsc(institutionId)) {
            if ("SCHEDULED".equals(record.getStatus()) && record.getPlannedDate().isBefore(today)) {
                record.updateProgress("DELAYED", null, "Overdue past planned date (" + record.getPlannedDate() + ")", record.getNotes());
                flagged++;
            }
        }
        if (flagged > 0) {
            audit.record(actorId, "NOTIFY_DELAYED_COVERAGE",
                "COURSE_COVERAGE", institutionId.toString(), "Flagged " + flagged + " delayed course coverage topic(s)");
        }
        return flagged;
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.AcademicPartnershipResponse> listPartnerships() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return partnerships.findAllByInstitutionIdOrderByStartsOnDesc(institutionId).stream()
            .map(p -> new GovernanceDtos.AcademicPartnershipResponse(
                p.getId(), p.getAcademicUnitId(),
                units.containsKey(p.getAcademicUnitId()) ? units.get(p.getAcademicUnitId()).getName() : "",
                p.getPartnerName(), p.getPartnershipType(), p.getScopeSummary(),
                p.getStartsOn(), p.getEndsOn(), p.getStatus()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.AcademicPartnershipResponse createPartnership(GovernanceDtos.AcademicPartnershipRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        AcademicPartnership entity = new AcademicPartnership(
            request.academicUnitId(), request.partnerName().trim(), request.partnershipType().trim().toUpperCase(),
            request.scopeSummary().trim(), request.startsOn(), request.endsOn());
        entity.assignInstitutionId(institutionId);
        AcademicPartnership saved = partnerships.save(entity);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.AcademicPartnershipResponse(
            saved.getId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getPartnerName(), saved.getPartnershipType(), saved.getScopeSummary(),
            saved.getStartsOn(), saved.getEndsOn(), saved.getStatus());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ResearchPublicationResponse> listPublications() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return publications.findAllByInstitutionIdOrderByPublicationYearDesc(institutionId).stream()
            .map(p -> new GovernanceDtos.ResearchPublicationResponse(
                p.getId(), p.getAcademicUnitId(),
                units.containsKey(p.getAcademicUnitId()) ? units.get(p.getAcademicUnitId()).getName() : "",
                p.getLeadAccountId(), userName(institutionId, p.getLeadAccountId()),
                p.getTitle(), p.getPublicationVenue(), p.getPublicationYear(), p.getDoiOrIsbn(), p.getStatus()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ResearchPublicationResponse createPublication(GovernanceDtos.ResearchPublicationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        ResearchPublication entity = new ResearchPublication(
            request.academicUnitId(), request.leadAccountId(), request.title().trim(),
            request.publicationVenue().trim(), request.publicationYear(), request.doiOrIsbn());
        entity.assignInstitutionId(institutionId);
        ResearchPublication saved = publications.save(entity);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.ResearchPublicationResponse(
            saved.getId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getLeadAccountId(), userName(institutionId, saved.getLeadAccountId()),
            saved.getTitle(), saved.getPublicationVenue(), saved.getPublicationYear(), saved.getDoiOrIsbn(), saved.getStatus());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ResearchFundingResponse> listResearchFunding() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return researchFunding.findAllByInstitutionIdOrderBySubmittedOnDesc(institutionId).stream()
            .map(r -> new GovernanceDtos.ResearchFundingResponse(
                r.getId(), r.getAcademicUnitId(),
                units.containsKey(r.getAcademicUnitId()) ? units.get(r.getAcademicUnitId()).getName() : "",
                r.getApplicantAccountId(), userName(institutionId, r.getApplicantAccountId()),
                r.getProjectTitle(), r.getFunderName(), r.getRequestedAmount(), r.getCurrency(),
                r.getStatus(), r.getSubmittedOn()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ResearchFundingResponse createResearchFunding(GovernanceDtos.ResearchFundingRequestBody request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        UUID actorId = scopeService.currentScope().accountId();
        ResearchFundingRequest entity = new ResearchFundingRequest(
            request.academicUnitId(), actorId, request.projectTitle().trim(), request.funderName().trim(),
            request.requestedAmount(), request.currency().trim().toUpperCase(), request.submittedOn());
        entity.assignInstitutionId(institutionId);
        ResearchFundingRequest saved = researchFunding.save(entity);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.ResearchFundingResponse(
            saved.getId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getApplicantAccountId(), userName(institutionId, saved.getApplicantAccountId()),
            saved.getProjectTitle(), saved.getFunderName(), saved.getRequestedAmount(), saved.getCurrency(),
            saved.getStatus(), saved.getSubmittedOn());
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.AcademicAdvisingResponse> listAdvisingCases() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return advisingCases.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(c -> toAdvisingResponse(c, institutionId, units))
            .toList();
    }

    @Transactional
    public GovernanceDtos.AcademicAdvisingResponse createAdvisingCase(GovernanceDtos.AcademicAdvisingRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        AcademicAdvisingCase entity = new AcademicAdvisingCase(
            request.studentId(), request.academicUnitId(),
            request.advisorAccountId() != null ? request.advisorAccountId() : scopeService.currentScope().accountId(),
            request.caseType().trim().toUpperCase(), request.summary().trim(), request.recommendation());
        entity.assignInstitutionId(institutionId);
        return toAdvisingResponse(advisingCases.save(entity), institutionId, unitMap(institutionId));
    }

    @Transactional
    public GovernanceDtos.AcademicAdvisingResponse updateAdvisingCaseStatus(UUID id, String status, String recommendation) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AcademicAdvisingCase entity = advisingCases.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Advising case not found"));
        scopeService.assertCanAccessUnit(entity.getAcademicUnitId());
        entity.updateStatus(status.trim().toUpperCase(), recommendation);
        return toAdvisingResponse(entity, institutionId, unitMap(institutionId));
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ProjectDefenceResponse> listProjectDefences() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return defenceSchedules.findAllByInstitutionIdOrderByScheduledAtAsc(institutionId).stream()
            .map(d -> new GovernanceDtos.ProjectDefenceResponse(
                d.getId(), d.getResearchProjectId(), d.getAcademicUnitId(),
                units.containsKey(d.getAcademicUnitId()) ? units.get(d.getAcademicUnitId()).getName() : "",
                d.getScheduledAt(), d.getVenue(), d.getPanelChair(), d.getOutcome(), d.getStatus()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ProjectDefenceResponse createProjectDefence(GovernanceDtos.ProjectDefenceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        scopeService.assertCanAccessUnit(request.academicUnitId());
        ProjectDefenceSchedule entity = new ProjectDefenceSchedule(
            request.researchProjectId(), request.academicUnitId(), request.scheduledAt(),
            request.venue().trim(), request.panelChair());
        entity.assignInstitutionId(institutionId);
        ProjectDefenceSchedule saved = defenceSchedules.save(entity);
        Map<UUID, AcademicUnit> units = unitMap(institutionId);
        return new GovernanceDtos.ProjectDefenceResponse(
            saved.getId(), saved.getResearchProjectId(), saved.getAcademicUnitId(),
            units.containsKey(saved.getAcademicUnitId()) ? units.get(saved.getAcademicUnitId()).getName() : "",
            saved.getScheduledAt(), saved.getVenue(), saved.getPanelChair(), saved.getOutcome(), saved.getStatus());
    }

    private GovernanceDtos.AcademicAdvisingResponse toAdvisingResponse(
            AcademicAdvisingCase c, UUID institutionId, Map<UUID, AcademicUnit> units) {
        String studentLabel = studentRepository == null ? c.getStudentId().toString()
            : studentRepository.findByIdAndInstitutionId(c.getStudentId(), institutionId)
                .map(s -> s.getStudentNumber() + " · " + s.getFirstName() + " " + s.getLastName())
                .orElse(c.getStudentId().toString());
        return new GovernanceDtos.AcademicAdvisingResponse(
            c.getId(), c.getStudentId(), studentLabel, c.getAcademicUnitId(),
            units.containsKey(c.getAcademicUnitId()) ? units.get(c.getAcademicUnitId()).getName() : "",
            c.getAdvisorAccountId(), userName(institutionId, c.getAdvisorAccountId()),
            c.getCaseType(), c.getSummary(), c.getRecommendation(), c.getStatus(), c.getCreatedAt());
    }

    // --- Helpers ---

    private AcademicUnit resolveSelectedUnit(
            UUID requestedUnitId, List<GovernanceDtos.UnitOption> primaryOptions,
            List<GovernanceDtos.UnitOption> fallbackOptions, List<AcademicUnit> allUnits) {
        UUID targetId = requestedUnitId;
        if (targetId == null && !primaryOptions.isEmpty()) targetId = primaryOptions.get(0).id();
        if (targetId == null && !fallbackOptions.isEmpty()) targetId = fallbackOptions.get(0).id();
        if (targetId == null) return null;
        UUID finalId = targetId;
        return allUnits.stream().filter(u -> u.getId().equals(finalId)).findFirst().orElse(null);
    }

    private Set<UUID> collectSubtreeIds(
            AcademicUnit root, List<AcademicUnit> allUnits, GovernanceDtos.ScopeSummaryResponse scope) {
        if (root == null) return scopeService.accessibleUnitIdSet();
        Set<UUID> ids = new LinkedHashSet<>();
        ids.add(root.getId());
        boolean added = true;
        while (added) {
            added = false;
            for (AcademicUnit unit : allUnits) {
                if (unit.getParentUnitId() != null && ids.contains(unit.getParentUnitId()) && ids.add(unit.getId())) {
                    added = true;
                }
            }
        }
        return ids;
    }

    private List<GovernanceDtos.WorkloadAlertRow> computeWorkloadAlerts(
            UUID institutionId, Set<UUID> scopedUnitIds, List<AcademicUnit> allUnits, List<StaffProfile> allStaff) {
        Map<UUID, String> unitNames = allUnits.stream()
            .collect(Collectors.toMap(AcademicUnit::getId, AcademicUnit::getName));
        List<StaffProfile> scopedStaff = allStaff.stream()
            .filter(s -> s.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE
                && s.getPrimaryAcademicUnitId() != null
                && scopedUnitIds.contains(s.getPrimaryAcademicUnitId()))
            .toList();
        if (scopedStaff.isEmpty()) return List.of();
        List<UUID> accountIds = scopedStaff.stream().map(StaffProfile::getAccountId).toList();
        Map<UUID, BigDecimal> workloadByAccount = new LinkedHashMap<>();
        entityManager.createQuery("""
            select w.accountId, coalesce(sum(w.workloadHours), 0) from StaffWorkloadAssignment w
            where w.institutionId = :institutionId and w.accountId in :accountIds and w.active = true
            group by w.accountId
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("accountIds", accountIds)
            .getResultList()
            .forEach(row -> workloadByAccount.put((UUID) row[0], (BigDecimal) row[1]));
        Map<UUID, Long> offeringsByAccount = new LinkedHashMap<>();
        entityManager.createQuery("""
            select o.assignedStaffId, count(o) from CourseOffering o
            where o.institutionId = :institutionId and o.assignedStaffId in :accountIds and o.active = true
            group by o.assignedStaffId
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("accountIds", accountIds)
            .getResultList()
            .forEach(row -> offeringsByAccount.put((UUID) row[0], ((Number) row[1]).longValue()));
        Map<UUID, String> namesByAccount = new LinkedHashMap<>();
        entityManager.createQuery("""
            select u.id, u.firstName, u.lastName from UserAccount u
            where u.institutionId = :institutionId and u.id in :accountIds
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("accountIds", accountIds)
            .getResultList()
            .forEach(row -> namesByAccount.put((UUID) row[0], row[1] + " " + row[2]));
        List<GovernanceDtos.WorkloadAlertRow> rows = new ArrayList<>();
        for (StaffProfile profile : scopedStaff) {
            BigDecimal hours = workloadByAccount.getOrDefault(profile.getAccountId(), BigDecimal.ZERO);
            long offerings = offeringsByAccount.getOrDefault(profile.getAccountId(), 0L);
            String flag = hours.compareTo(new BigDecimal("18")) > 0 || offerings > 4
                ? "OVERLOADED"
                : (hours.compareTo(new BigDecimal("4")) < 0 && offerings == 0 ? "UNDERUTILISED" : "BALANCED");
            rows.add(new GovernanceDtos.WorkloadAlertRow(
                profile.getAccountId(), namesByAccount.getOrDefault(profile.getAccountId(), profile.getAccountId().toString()),
                profile.getEmployeeNumber(),
                unitNames.getOrDefault(profile.getPrimaryAcademicUnitId(), ""),
                hours, offerings, flag));
        }
        return rows;
    }

    private Map<UUID, Long> countStudentsByProgrammes(UUID institutionId, List<UUID> programmeIds) {
        if (programmeIds.isEmpty()) return Map.of();
        return countMap(entityManager.createQuery("""
            select s.programmeId, count(s) from Student s
            where s.institutionId = :institutionId and s.programmeId in :programmeIds
            group by s.programmeId
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("programmeIds", programmeIds)
            .getResultList());
    }

    private Map<UUID, Long> countOfferingsByProgrammes(UUID institutionId, List<UUID> programmeIds, UUID academicPeriodId) {
        if (programmeIds.isEmpty()) return Map.of();
        return countMap(entityManager.createQuery("""
            select o.programmeId, count(o) from CourseOffering o
            where o.institutionId = :institutionId and o.programmeId in :programmeIds and o.active = true
              and (:periodId is null or o.academicPeriodId = :periodId)
            group by o.programmeId
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("programmeIds", programmeIds)
            .setParameter("periodId", academicPeriodId)
            .getResultList());
    }

    private Map<UUID, Long> countResultsByProgrammesAndStatuses(
            UUID institutionId, List<UUID> programmeIds, UUID academicPeriodId, List<String> statuses) {
        if (programmeIds.isEmpty()) return Map.of();
        List<com.server.TIMS.examinations.domain.ResultStatus> enumStatuses = statuses.stream()
            .map(com.server.TIMS.examinations.domain.ResultStatus::valueOf).toList();
        return countMap(entityManager.createQuery("""
            select o.programmeId, count(r) from CourseResult r, CourseOffering o
            where r.institutionId = :institutionId and o.institutionId = :institutionId
              and r.offeringId = o.id and o.programmeId in :programmeIds
              and (:periodId is null or o.academicPeriodId = :periodId)
              and r.status in :statuses
            group by o.programmeId
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("programmeIds", programmeIds)
            .setParameter("periodId", academicPeriodId)
            .setParameter("statuses", enumStatuses)
            .getResultList());
    }

    private Map<UUID, Long> countMap(List<Object[]> rows) {
        Map<UUID, Long> counts = new LinkedHashMap<>();
        rows.forEach(row -> counts.put((UUID) row[0], ((Number) row[1]).longValue()));
        return counts;
    }

    private long sumCounts(Map<UUID, Long> counts, List<UUID> programmeIds) {
        return programmeIds.stream().mapToLong(id -> counts.getOrDefault(id, 0L)).sum();
    }

    private String offeringLabel(UUID institutionId, UUID offeringId) {
        List<Object[]> rows = entityManager.createQuery("""
            select u.code, u.title, o.cohort from CourseOffering o, CourseUnit u
            where o.institutionId = :institutionId and u.institutionId = :institutionId
              and o.id = :offeringId and o.courseUnitId = u.id
            """, Object[].class)
            .setParameter("institutionId", institutionId)
            .setParameter("offeringId", offeringId)
            .getResultList();
        if (rows.isEmpty()) return offeringId.toString();
        Object[] row = rows.get(0);
        return row[0] + " · " + row[1] + (row[2] != null ? " (" + row[2] + ")" : "");
    }

    private Map<UUID, AcademicUnit> unitMap(UUID institutionId) {
        return academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId).stream()
            .collect(Collectors.toMap(AcademicUnit::getId, u -> u));
    }

    private String userName(UUID institutionId, UUID accountId) {
        if (accountId == null) return "";
        return users.findByIdAndInstitutionId(accountId, institutionId)
            .map(UserAccount::getFirstName).isPresent()
            ? users.findByIdAndInstitutionId(accountId, institutionId)
                .map(u -> u.getFirstName() + " " + u.getLastName()).orElse("")
            : accountId.toString();
    }

    private GovernanceDtos.AuthorityDelegationResponse toDelegationResponse(
            AuthorityDelegation d, UUID institutionId, Map<UUID, AcademicUnit> units) {
        List<String> perms = d.getPermissionsCsv() == null ? List.of()
            : Arrays.stream(d.getPermissionsCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new GovernanceDtos.AuthorityDelegationResponse(
            d.getId(), d.getDelegatorAccountId(), userName(institutionId, d.getDelegatorAccountId()),
            d.getDelegateAccountId(), userName(institutionId, d.getDelegateAccountId()),
            d.getAcademicUnitId(), d.getAcademicUnitId() != null && units.containsKey(d.getAcademicUnitId())
                ? units.get(d.getAcademicUnitId()).getName() : null,
            d.getScopeType(), perms, d.getReason(), d.getStartsOn(), d.getEndsOn(), d.isActive(), d.getRevokedAt());
    }

    private GovernanceDtos.GovernanceMeetingResponse toMeetingResponse(
            GovernanceMeeting m, UUID institutionId, Map<UUID, AcademicUnit> units) {
        List<GovernanceDtos.GovernanceResolutionResponse> resList = resolutions
            .findAllByInstitutionIdAndMeetingIdOrderByResolutionNumberAsc(institutionId, m.getId()).stream()
            .map(r -> toResolutionResponse(r, institutionId)).toList();
        return new GovernanceDtos.GovernanceMeetingResponse(
            m.getId(), m.getAcademicUnitId(),
            units.containsKey(m.getAcademicUnitId()) ? units.get(m.getAcademicUnitId()).getName() : "",
            m.getScopeLevel(), m.getTitle(), m.getScheduledAt(), m.getLocation(),
            m.getAgenda(), m.getMinutes(), m.getAttendanceSummary(), m.getStatus(), resList);
    }

    private GovernanceDtos.GovernanceResolutionResponse toResolutionResponse(
            GovernanceResolution r, UUID institutionId) {
        return new GovernanceDtos.GovernanceResolutionResponse(
            r.getId(), r.getMeetingId(), r.getResolutionNumber(), r.getTitle(), r.getDescription(),
            r.getAssignedToAccountId(), userName(institutionId, r.getAssignedToAccountId()),
            r.getDueOn(), r.getStatus(), r.getCompletedAt());
    }

    private GovernanceDtos.UnitResourceRequestResponse toResourceRequestResponse(
            UnitResourceRequest r, UUID institutionId, Map<UUID, AcademicUnit> units) {
        return new GovernanceDtos.UnitResourceRequestResponse(
            r.getId(), r.getAcademicUnitId(),
            units.containsKey(r.getAcademicUnitId()) ? units.get(r.getAcademicUnitId()).getName() : "",
            r.getRequestType(), r.getTitle(), r.getJustification(), r.getEstimatedAmount(),
            r.getCurrency(), r.getPriority(), r.getStatus(), r.getRequestedBy(),
            userName(institutionId, r.getRequestedBy()), r.getCreatedAt());
    }
}
