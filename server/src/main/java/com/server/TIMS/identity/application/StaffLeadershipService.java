package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffLeadershipDtos;
import com.server.TIMS.identity.domain.StaffLeadershipAppointment;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffLeadershipPosition;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.repository.StaffLeadershipAppointmentRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institution.domain.Campus;
import com.server.TIMS.institution.repository.CampusRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class StaffLeadershipService {
    private final StaffLeadershipAppointmentRepository appointments;
    private final StaffProfileRepository profiles;
    private final AcademicUnitRepository academicUnits;
    private final CampusRepository campuses;
    private final UserAccountRepository users;
    private final AuditService audit;

    public StaffLeadershipService(StaffLeadershipAppointmentRepository appointments,
                                  StaffProfileRepository profiles,
                                  AcademicUnitRepository academicUnits,
                                  CampusRepository campuses,
                                  UserAccountRepository users,
                                  AuditService audit) {
        this.appointments = appointments;
        this.profiles = profiles;
        this.academicUnits = academicUnits;
        this.campuses = campuses;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StaffLeadershipDtos.Response> list(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var profile = profiles.findByAccountIdAndInstitutionId(accountId, institutionId);
        if (profile.isEmpty()) return List.of();
        return appointments.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<StaffLeadershipDtos.CampusOption> campuses() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return campuses.findAllByInstitutionId(institutionId).stream()
            .filter(Campus::isActive)
            .sorted(java.util.Comparator.comparing(Campus::getName, String.CASE_INSENSITIVE_ORDER))
            .map(campus -> new StaffLeadershipDtos.CampusOption(campus.getId(), campus.getCode(), campus.getName()))
            .toList();
    }

    @Transactional
    public StaffLeadershipDtos.Response appoint(UUID accountId, StaffLeadershipDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffProfile profile = requireStaff(accountId, institutionId);
        if (profile.getEmploymentStatus() == StaffEmploymentStatus.TERMINATED) {
            throw new IllegalArgumentException("A terminated staff member cannot receive a leadership appointment");
        }

        AcademicUnit unit = validateScope(request.position(), request.academicUnitId(),
            request.campusId(), institutionId);
        Campus campus = request.campusId() == null ? null : findActiveCampus(request.campusId(), institutionId);
        StaffLeadershipAppointment appointment = new StaffLeadershipAppointment(accountId, request.position(),
            unit == null ? null : unit.getId(), campus == null ? null : campus.getId(), request.startsOn(),
            request.acting(), request.appointmentReason().trim(), clean(request.appointmentReference()), actorId);
        appointment.assignInstitutionId(institutionId);
        appointments.save(appointment);
        audit.record(actorId, "CREATE", "STAFF_LEADERSHIP_APPOINTMENT", appointment.getId().toString(),
            "Leadership appointment " + request.position() + " recorded for staff account " + accountId);
        return toResponse(appointment);
    }

    @Transactional
    public StaffLeadershipDtos.Response end(UUID accountId, UUID appointmentId,
                                             StaffLeadershipDtos.EndRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        requireStaff(accountId, institutionId);
        StaffLeadershipAppointment appointment = appointments
            .findByIdAndInstitutionIdAndAccountIdForUpdate(appointmentId, institutionId, accountId)
            .orElseThrow(() -> new IllegalArgumentException("Leadership appointment not found"));
        appointment.end(request.endsOn(), request.reason().trim(), actorId);
        audit.record(actorId, "END", "STAFF_LEADERSHIP_APPOINTMENT", appointmentId.toString(),
            "Leadership appointment ended for staff account " + accountId + ": " + request.reason().trim());
        return toResponse(appointment);
    }

    private AcademicUnit validateScope(StaffLeadershipPosition position, UUID unitId,
                                       UUID campusId, UUID institutionId) {
        if (position == StaffLeadershipPosition.DEAN_OF_STUDENTS) {
            if (unitId != null) {
                throw new IllegalArgumentException("Dean of Students appointments use institution or campus scope");
            }
            return null;
        }
        if (campusId != null) {
            throw new IllegalArgumentException("Academic leadership appointments must use an academic-unit scope");
        }
        if (unitId == null) {
            throw new IllegalArgumentException("An academic unit is required for this leadership appointment");
        }
        AcademicUnit unit = academicUnits.findByIdAndInstitutionId(unitId, institutionId)
            .filter(AcademicUnit::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Academic unit is unavailable"));
        boolean validType = position == StaffLeadershipPosition.HEAD_OF_DEPARTMENT
            ? unit.getType() == AcademicUnitType.DEPARTMENT
            : unit.getType() == AcademicUnitType.FACULTY || unit.getType() == AcademicUnitType.SCHOOL;
        if (!validType) {
            throw new IllegalArgumentException(position == StaffLeadershipPosition.HEAD_OF_DEPARTMENT
                ? "A Head of Department appointment must be scoped to a department"
                : "A Dean of Faculty appointment must be scoped to a faculty or school");
        }
        return unit;
    }

    private Campus findActiveCampus(UUID campusId, UUID institutionId) {
        return campuses.findByIdAndInstitutionId(campusId, institutionId)
            .filter(Campus::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Campus is unavailable"));
    }

    private StaffLeadershipDtos.Response toResponse(StaffLeadershipAppointment row) {
        UUID institutionId = row.getInstitutionId();
        AcademicUnit unit = row.getAcademicUnitId() == null ? null
            : academicUnits.findByIdAndInstitutionId(row.getAcademicUnitId(), institutionId).orElse(null);
        Campus campus = row.getCampusId() == null ? null
            : campuses.findByIdAndInstitutionId(row.getCampusId(), institutionId).orElse(null);
        String scopeType = unit != null ? "ACADEMIC_UNIT" : campus != null ? "CAMPUS" : "INSTITUTION";
        String appointedByName = users.findByIdAndInstitutionId(row.getAppointedBy(), institutionId)
            .map(user -> user.getFirstName() + " " + user.getLastName()).orElse(null);
        String endedByName = row.getEndedBy() == null ? null
            : users.findByIdAndInstitutionId(row.getEndedBy(), institutionId)
                .map(user -> user.getFirstName() + " " + user.getLastName()).orElse(null);
        return new StaffLeadershipDtos.Response(row.getId(), row.getPosition(), scopeType,
            row.getAcademicUnitId(), unit == null ? null : unit.getName(),
            unit == null ? null : unit.getType().name(), row.getCampusId(),
            campus == null ? null : campus.getName(), row.getStartsOn(), row.getEndsOn(),
            row.isActing(), row.isActiveOn(LocalDate.now()), row.getAppointmentReason(),
            row.getAppointmentReference(), row.getAppointedBy(), appointedByName, row.getAppointedAt(),
            row.getEndedBy(), endedByName, row.getEndedAt(), row.getEndReason());
    }

    private StaffProfile requireStaff(UUID accountId, UUID institutionId) {
        return profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
