package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.domain.AcademicUnitType;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.ProgrammeRepository;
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
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StaffLeadershipService {
    private final StaffLeadershipAppointmentRepository appointments;
    private final StaffProfileRepository profiles;
    private final AcademicUnitRepository academicUnits;
    private final ProgrammeRepository programmes;
    private final CampusRepository campuses;
    private final UserAccountRepository users;
    private final AuditService audit;

    public StaffLeadershipService(StaffLeadershipAppointmentRepository appointments,
                                  StaffProfileRepository profiles,
                                  AcademicUnitRepository academicUnits,
                                  ProgrammeRepository programmes,
                                  CampusRepository campuses,
                                  UserAccountRepository users,
                                  AuditService audit) {
        this.appointments = appointments;
        this.profiles = profiles;
        this.academicUnits = academicUnits;
        this.programmes = programmes;
        this.campuses = campuses;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StaffLeadershipDtos.Response> list(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var profile = profiles.findByAccountIdAndInstitutionId(accountId, institutionId);
        if (profile.isEmpty()) return List.of();
        return toResponses(appointments.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId));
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

        AppointmentScope scope = validateScope(request, institutionId);
        StaffLeadershipAppointment appointment = new StaffLeadershipAppointment(accountId, request.position(),
            scope.unit() == null ? null : scope.unit().getId(), scope.programmeId(),
            scope.campus() == null ? null : scope.campus().getId(), request.startsOn(),
            request.acting(), request.appointmentReason().trim(), clean(request.appointmentReference()), actorId);
        appointment.assignInstitutionId(institutionId);
        appointments.save(appointment);
        audit.record(actorId, "CREATE", "STAFF_LEADERSHIP_APPOINTMENT", appointment.getId().toString(),
            "Leadership appointment " + request.position() + " recorded for staff account " + accountId);
        return toResponses(List.of(appointment)).get(0);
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
        return toResponses(List.of(appointment)).get(0);
    }

    private AppointmentScope validateScope(StaffLeadershipDtos.CreateRequest request, UUID institutionId) {
        StaffLeadershipPosition position = request.position();
        UUID unitId = request.academicUnitId();
        UUID programmeId = request.programmeId();
        UUID campusId = request.campusId();
        if (position == StaffLeadershipPosition.DEAN_OF_STUDENTS) {
            if (unitId != null || programmeId != null) {
                throw new IllegalArgumentException("Dean of Students appointments use institution or campus scope");
            }
            return new AppointmentScope(null, null,
                campusId == null ? null : findActiveCampus(campusId, institutionId));
        }
        if (position != StaffLeadershipPosition.DEAN_OF_FACULTY
            && position != StaffLeadershipPosition.DEPUTY_DEAN
            && position != StaffLeadershipPosition.HEAD_OF_DEPARTMENT
            && position != StaffLeadershipPosition.PROGRAMME_COORDINATOR
            && position != StaffLeadershipPosition.EXAMINATION_COORDINATOR
            && position != StaffLeadershipPosition.TIMETABLE_COORDINATOR) {
            throw new IllegalArgumentException("This leadership position cannot be appointed through academic scope");
        }
        if (campusId != null) {
            throw new IllegalArgumentException("Academic leadership appointments cannot use a campus scope");
        }
        if (position == StaffLeadershipPosition.PROGRAMME_COORDINATOR) {
            if (unitId != null || programmeId == null) {
                throw new IllegalArgumentException("Programme Coordinator appointments require exactly one programme");
            }
            var programme = programmes.findByIdAndInstitutionId(programmeId, institutionId)
                .filter(com.server.TIMS.academic.domain.Programme::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Programme is unavailable"));
            return new AppointmentScope(null, programme.getId(), null);
        }
        boolean flexibleCoordinator = position == StaffLeadershipPosition.EXAMINATION_COORDINATOR
            || position == StaffLeadershipPosition.TIMETABLE_COORDINATOR;
        if (flexibleCoordinator && ((unitId == null) == (programmeId == null))) {
            throw new IllegalArgumentException("Coordinator appointments require exactly one academic unit or programme");
        }
        if (programmeId != null) {
            if (!flexibleCoordinator) {
                throw new IllegalArgumentException("This appointment must use an academic-unit scope");
            }
            var programme = programmes.findByIdAndInstitutionId(programmeId, institutionId)
                .filter(com.server.TIMS.academic.domain.Programme::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Programme is unavailable"));
            return new AppointmentScope(null, programme.getId(), null);
        }
        if (unitId == null) {
            throw new IllegalArgumentException("An academic unit is required for this leadership appointment");
        }
        AcademicUnit unit = academicUnits.findByIdAndInstitutionId(unitId, institutionId)
            .filter(AcademicUnit::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Academic unit is unavailable"));
        boolean validType = position == StaffLeadershipPosition.HEAD_OF_DEPARTMENT
            ? unit.getType() == AcademicUnitType.DEPARTMENT
            : flexibleCoordinator
                ? unit.getType() == AcademicUnitType.FACULTY || unit.getType() == AcademicUnitType.SCHOOL
                    || unit.getType() == AcademicUnitType.DEPARTMENT
                : unit.getType() == AcademicUnitType.FACULTY || unit.getType() == AcademicUnitType.SCHOOL;
        if (!validType) {
            throw new IllegalArgumentException(position == StaffLeadershipPosition.HEAD_OF_DEPARTMENT
                ? "A Head of Department appointment must be scoped to a department"
                : flexibleCoordinator
                    ? "Coordinator appointments must be scoped to a faculty, school, department, or programme"
                    : "A Dean of Faculty appointment must be scoped to a faculty or school");
        }
        return new AppointmentScope(unit, null, null);
    }

    private record AppointmentScope(AcademicUnit unit, UUID programmeId, Campus campus) {}

    private Campus findActiveCampus(UUID campusId, UUID institutionId) {
        return campuses.findByIdAndInstitutionId(campusId, institutionId)
            .filter(Campus::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Campus is unavailable"));
    }

    private List<StaffLeadershipDtos.Response> toResponses(List<StaffLeadershipAppointment> rows) {
        if (rows.isEmpty()) return List.of();
        UUID institutionId = rows.get(0).getInstitutionId();
        Set<UUID> unitIds = rows.stream().map(StaffLeadershipAppointment::getAcademicUnitId)
            .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<UUID> programmeIds = rows.stream().map(StaffLeadershipAppointment::getProgrammeId)
            .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<UUID> campusIds = rows.stream().map(StaffLeadershipAppointment::getCampusId)
            .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, AcademicUnit> unitsById = unitIds.isEmpty() ? Map.of()
            : academicUnits.findAllByInstitutionIdAndIdIn(institutionId, unitIds).stream()
                .collect(Collectors.toMap(AcademicUnit::getId, unit -> unit));
        Map<UUID, Programme> programmesById = programmeIds.isEmpty() ? Map.of()
            : programmes.findAllByInstitutionIdAndIdIn(institutionId, programmeIds).stream()
                .collect(Collectors.toMap(Programme::getId, programme -> programme));
        Map<UUID, Campus> campusesById = campusIds.isEmpty() ? Map.of()
            : campuses.findAllByInstitutionIdAndIdIn(institutionId, campusIds).stream()
                .collect(Collectors.toMap(Campus::getId, campus -> campus));
        Set<UUID> actorIds = rows.stream().flatMap(row -> java.util.stream.Stream.of(row.getAppointedBy(), row.getEndedBy()))
            .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, String> actorNames = users.findAllByInstitutionIdAndIdIn(institutionId, actorIds).stream()
            .collect(Collectors.toMap(user -> user.getId(),
                user -> user.getFirstName() + " " + user.getLastName()));
        return rows.stream().map(row -> toResponse(row, unitsById, programmesById, campusesById, actorNames)).toList();
    }

    private StaffLeadershipDtos.Response toResponse(
            StaffLeadershipAppointment row,
            Map<UUID, AcademicUnit> unitsById,
            Map<UUID, Programme> programmesById,
            Map<UUID, Campus> campusesById,
            Map<UUID, String> actorNames) {
        AcademicUnit unit = row.getAcademicUnitId() == null ? null : unitsById.get(row.getAcademicUnitId());
        var programme = row.getProgrammeId() == null ? null : programmesById.get(row.getProgrammeId());
        Campus campus = row.getCampusId() == null ? null : campusesById.get(row.getCampusId());
        String scopeType = unit != null ? "ACADEMIC_UNIT"
            : programme != null ? "PROGRAMME" : campus != null ? "CAMPUS" : "INSTITUTION";
        return new StaffLeadershipDtos.Response(row.getId(), row.getPosition(), scopeType,
            row.getAcademicUnitId(), unit == null ? null : unit.getName(),
            unit == null ? null : unit.getType().name(),
            row.getProgrammeId(), programme == null ? null : programme.getName(), row.getCampusId(),
            campus == null ? null : campus.getName(), row.getStartsOn(), row.getEndsOn(),
            row.isActing(), row.isActiveOn(LocalDate.now()), row.getAppointmentReason(),
            row.getAppointmentReference(), row.getAppointedBy(), actorNames.get(row.getAppointedBy()), row.getAppointedAt(),
            row.getEndedBy(), row.getEndedBy() == null ? null : actorNames.get(row.getEndedBy()),
            row.getEndedAt(), row.getEndReason());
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
