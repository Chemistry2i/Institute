package com.server.TIMS.accommodation.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.accommodation.api.AccommodationDtos;
import com.server.TIMS.accommodation.domain.AccommodationApplication;
import com.server.TIMS.accommodation.domain.AccommodationApplicationStatus;
import com.server.TIMS.accommodation.domain.MaintenanceRequest;
import com.server.TIMS.accommodation.domain.MaintenanceStatus;
import com.server.TIMS.accommodation.domain.Residence;
import com.server.TIMS.accommodation.domain.ResidenceRoom;
import com.server.TIMS.accommodation.domain.RoomAllocation;
import com.server.TIMS.accommodation.domain.RoomAllocationStatus;
import com.server.TIMS.accommodation.repository.AccommodationApplicationRepository;
import com.server.TIMS.accommodation.repository.MaintenanceRequestRepository;
import com.server.TIMS.accommodation.repository.ResidenceRepository;
import com.server.TIMS.accommodation.repository.ResidenceRoomRepository;
import com.server.TIMS.accommodation.repository.RoomAllocationRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AccommodationService {
    private static final List<RoomAllocationStatus> OCCUPYING_STATUSES =
        List.of(RoomAllocationStatus.RESERVED, RoomAllocationStatus.CHECKED_IN);
    private static final List<MaintenanceStatus> OPEN_MAINTENANCE_STATUSES =
        List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS);

    private final ResidenceRepository residences;
    private final ResidenceRoomRepository rooms;
    private final AccommodationApplicationRepository applications;
    private final RoomAllocationRepository allocations;
    private final MaintenanceRequestRepository maintenance;
    private final StudentRepository students;
    private final AcademicPeriodRepository periods;
    private final CurrentStudentProvider currentStudent;
    private final AuditService audit;
    private final FinanceService finance;

    public AccommodationService(ResidenceRepository residences, ResidenceRoomRepository rooms,
                                AccommodationApplicationRepository applications,
                                RoomAllocationRepository allocations,
                                MaintenanceRequestRepository maintenance, StudentRepository students,
                                AcademicPeriodRepository periods, CurrentStudentProvider currentStudent,
                                AuditService audit, FinanceService finance) {
        this.residences = residences;
        this.rooms = rooms;
        this.applications = applications;
        this.allocations = allocations;
        this.maintenance = maintenance;
        this.students = students;
        this.periods = periods;
        this.currentStudent = currentStudent;
        this.audit = audit;
        this.finance = finance;
    }

    @Transactional(readOnly = true)
    public AccommodationDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Set<UUID> activeResidenceIds = residences.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .filter(Residence::isActive).map(Residence::getId).collect(Collectors.toSet());
        List<ResidenceRoom> activeRooms = rooms.findAllByInstitutionIdAndActiveTrueOrderByRoomNumberAsc(institutionId)
            .stream().filter(room -> activeResidenceIds.contains(room.getResidenceId())).toList();
        long totalBeds = activeRooms.stream().mapToLong(ResidenceRoom::getCapacity).sum();
        Map<UUID, Long> occupiedByRoom = occupancyCounts(institutionId);
        long occupiedBeds = activeRooms.stream().mapToLong(room -> occupiedByRoom.getOrDefault(room.getId(), 0L)).sum();
        return new AccommodationDtos.OverviewResponse(
            activeResidenceIds.size(),
            totalBeds, occupiedBeds, Math.max(0, totalBeds - occupiedBeds),
            applications.countByInstitutionIdAndStatus(institutionId, AccommodationApplicationStatus.PENDING),
            allocations.countByInstitutionIdAndStatusIn(institutionId, List.of(RoomAllocationStatus.CHECKED_IN)),
            maintenance.countByInstitutionIdAndStatusIn(institutionId, OPEN_MAINTENANCE_STATUSES));
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.ResidenceResponse> residences() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<Residence> rows = residences.findAllByInstitutionIdOrderByNameAsc(institutionId);
        if (rows.isEmpty()) return List.of();
        Map<UUID, List<ResidenceRoom>> roomsByResidence = rooms
            .findAllByInstitutionIdAndResidenceIdInOrderByRoomNumberAsc(institutionId,
                rows.stream().map(Residence::getId).toList())
            .stream().collect(Collectors.groupingBy(ResidenceRoom::getResidenceId));
        Map<UUID, Long> occupiedByRoom = occupancyCounts(institutionId);
        return rows.stream().map(residence -> {
            List<ResidenceRoom> residenceRooms = roomsByResidence.getOrDefault(residence.getId(), List.of());
            List<ResidenceRoom> activeRooms = residenceRooms.stream().filter(ResidenceRoom::isActive).toList();
            long beds = activeRooms.stream().mapToLong(ResidenceRoom::getCapacity).sum();
            long occupied = activeRooms.stream().mapToLong(room -> occupiedByRoom.getOrDefault(room.getId(), 0L)).sum();
            return new AccommodationDtos.ResidenceResponse(residence.getId(), residence.getCode(),
                residence.getName(), residence.getLocation(), residence.isActive(), beds, occupied,
                Math.max(0, beds - occupied), residenceRooms.size());
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.ResidenceResponse> studentResidences() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return residences().stream().filter(AccommodationDtos.ResidenceResponse::active).toList();
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.AcademicPeriodOption> studentPeriods() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return periods.findAllByInstitutionIdAndActiveTrue(institutionId).stream()
            .map(period -> new AccommodationDtos.AcademicPeriodOption(period.getId(),
                period.getAcademicYear(), period.getSemester().name(), period.getStartsOn(), period.getEndsOn()))
            .toList();
    }

    @Transactional
    public AccommodationDtos.ResidenceResponse createResidence(AccommodationDtos.ResidenceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        String code = request.code().trim().toUpperCase();
        if (residences.existsByInstitutionIdAndCodeIgnoreCase(institutionId, code)) {
            throw new IllegalArgumentException("Residence code is already in use");
        }
        Residence residence = new Residence(code, request.name().trim(), request.location().trim());
        residence.update(request.name().trim(), request.location().trim(), request.active());
        residence.assignInstitutionId(institutionId);
        residences.save(residence);
        audit.record(actorId, "CREATE", "RESIDENCE", residence.getId().toString(),
            "Residence " + code + " created");
        return new AccommodationDtos.ResidenceResponse(residence.getId(), residence.getCode(),
            residence.getName(), residence.getLocation(), residence.isActive(), 0, 0, 0, 0);
    }

    @Transactional
    public AccommodationDtos.ResidenceResponse updateResidence(UUID residenceId,
        AccommodationDtos.ResidenceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Residence residence = residences.findByIdAndInstitutionIdForUpdate(residenceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Residence not found"));
        if (!residence.getCode().equalsIgnoreCase(request.code().trim())) {
            throw new IllegalArgumentException("Residence code cannot be changed");
        }
        residence.update(request.name().trim(), request.location().trim(), request.active());
        audit.record(actorId, "UPDATE", "RESIDENCE", residenceId.toString(), "Residence details updated");
        return residenceResponse(residence, institutionId);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.RoomResponse> rooms() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return roomResponses(rooms.findAllByInstitutionIdOrderByRoomNumberAsc(institutionId), institutionId);
    }

    @Transactional
    public AccommodationDtos.RoomResponse createRoom(AccommodationDtos.RoomRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Residence residence = residences.findByIdAndInstitutionId(request.residenceId(), institutionId)
            .filter(Residence::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Residence not found"));
        String roomNumber = request.roomNumber().trim();
        if (rooms.existsByInstitutionIdAndResidenceIdAndRoomNumberIgnoreCase(
            institutionId, residence.getId(), roomNumber)) {
            throw new IllegalArgumentException("Room number is already in use in this residence");
        }
        ResidenceRoom room = new ResidenceRoom(residence.getId(), roomNumber, request.roomType().trim(),
            request.capacity(), request.feePerPeriod(), request.currency().trim().toUpperCase());
        room.update(roomNumber, request.roomType().trim(), request.capacity(), request.feePerPeriod(),
            request.currency().trim().toUpperCase(), request.active());
        room.assignInstitutionId(institutionId);
        rooms.save(room);
        audit.record(actorId, "CREATE", "RESIDENCE_ROOM", room.getId().toString(),
            "Room " + roomNumber + " created in " + residence.getName());
        return roomResponse(room, residence, 0);
    }

    @Transactional
    public AccommodationDtos.BulkRoomResponse createRoomsBulk(AccommodationDtos.BulkRoomRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Residence residence = residences.findByIdAndInstitutionId(request.residenceId(), institutionId)
            .filter(Residence::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Residence not found"));
        if (request.endNumber() < request.startNumber()) {
            throw new IllegalArgumentException("End number must be greater than or equal to start number");
        }
        int requested = request.endNumber() - request.startNumber() + 1;
        if (requested > 2000) {
            throw new IllegalArgumentException("Generate at most 2,000 rooms per batch");
        }
        String prefix = request.wingPrefix() == null ? "" : request.wingPrefix().trim();
        String sep = request.separator() == null ? "" : request.separator();
        int pad = Math.max(0, Math.min(6, request.zeroPad()));
        String roomType = request.roomType().trim();
        String currency = request.currency().trim().toUpperCase();
        Set<String> existing = rooms.findAllByInstitutionIdAndResidenceIdInOrderByRoomNumberAsc(
                institutionId, List.of(residence.getId())).stream()
            .map(r -> r.getRoomNumber().toUpperCase())
            .collect(Collectors.toCollection(java.util.HashSet::new));
        List<ResidenceRoom> toSave = new ArrayList<>();
        List<String> samples = new ArrayList<>();
        int created = 0;
        int skipped = 0;
        for (int n = request.startNumber(); n <= request.endNumber(); n++) {
            String num = pad > 0 ? String.format("%0" + pad + "d", n) : String.valueOf(n);
            String roomNumber = (prefix.isEmpty() ? num : prefix + sep + num).trim();
            if (roomNumber.length() > 30) {
                throw new IllegalArgumentException("Generated room number exceeds 30 characters: " + roomNumber);
            }
            if (samples.size() < 8) {
                samples.add(roomNumber);
            }
            if (!existing.add(roomNumber.toUpperCase())) {
                skipped++;
                continue;
            }
            ResidenceRoom room = new ResidenceRoom(residence.getId(), roomNumber, roomType,
                request.capacity(), request.feePerPeriod(), currency);
            room.update(roomNumber, roomType, request.capacity(), request.feePerPeriod(), currency, request.active());
            room.assignInstitutionId(institutionId);
            toSave.add(room);
            created++;
        }
        if (!toSave.isEmpty()) {
            rooms.saveAll(toSave);
        }
        audit.record(actorId, "BULK_CREATE", "RESIDENCE_ROOM", residence.getId().toString(),
            "Bulk created " + created + " rooms in " + residence.getName() + " (skipped " + skipped + ")");
        return new AccommodationDtos.BulkRoomResponse(requested, created, skipped, samples);
    }

    @Transactional
    public AccommodationDtos.RoomResponse updateRoom(UUID roomId, AccommodationDtos.RoomRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResidenceRoom room = rooms.findByIdAndInstitutionIdForUpdate(roomId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room not found"));
        if (!room.getResidenceId().equals(request.residenceId())) {
            throw new IllegalArgumentException("A room cannot be moved to another residence");
        }
        Residence residence = residences.findByIdAndInstitutionId(room.getResidenceId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Room residence is missing from this institution"));
        if (rooms.existsByInstitutionIdAndResidenceIdAndRoomNumberIgnoreCase(
            institutionId, residence.getId(), request.roomNumber().trim())
            && !room.getRoomNumber().equalsIgnoreCase(request.roomNumber().trim())) {
            throw new IllegalArgumentException("Room number is already in use in this residence");
        }
        long occupied = occupiedCount(room, institutionId);
        if (request.capacity() < occupied) {
            throw new IllegalArgumentException("Room capacity cannot be lower than its current occupants");
        }
        room.update(request.roomNumber().trim(), request.roomType().trim(), request.capacity(),
            request.feePerPeriod(), request.currency().trim().toUpperCase(), request.active());
        audit.record(actorId, "UPDATE", "RESIDENCE_ROOM", roomId.toString(), "Room details updated");
        return roomResponse(room, residence, occupied);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.ApplicationResponse> applications() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return applicationResponses(applications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId), institutionId);
    }

    @Transactional
    public AccommodationDtos.ApplicationResponse createApplication(AccommodationDtos.ApplicationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = students.findByIdAndInstitutionIdForUpdate(request.studentId(), institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
        AcademicPeriod period = activePeriod(request.academicPeriodId(), institutionId);
        Residence preferred = preferredResidence(request.preferredResidenceId(), institutionId);
        return createApplication(student, period, preferred, request.requestNote(), institutionId, actorId);
    }

    @Transactional
    public AccommodationDtos.ApplicationResponse createStudentApplication(
        AccommodationDtos.StudentApplicationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student linkedStudent = currentStudent.currentStudent();
        Student student = students.findByIdAndInstitutionIdForUpdate(linkedStudent.getId(), institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student record not found"));
        AcademicPeriod period = activePeriod(request.academicPeriodId(), institutionId);
        Residence preferred = preferredResidence(request.preferredResidenceId(), institutionId);
        return createApplication(student, period, preferred, request.requestNote(), institutionId, actorId);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.ApplicationResponse> studentApplications() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return applicationResponses(applications.findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
            institutionId, student.getId()), institutionId);
    }

    @Transactional
    public void withdrawStudentApplication(UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Student student = currentStudent.currentStudent();
        AccommodationApplication application = applications.findByIdAndInstitutionIdForUpdate(applicationId, institutionId)
            .filter(row -> row.getStudentId().equals(student.getId()))
            .orElseThrow(() -> new IllegalArgumentException("Housing application not found"));
        application.withdraw();
        audit.record(actorId, "WITHDRAW", "ACCOMMODATION_APPLICATION", applicationId.toString(),
            "Student withdrew housing application " + application.getReference());
    }

    @Transactional
    public AccommodationDtos.ApplicationResponse rejectApplication(UUID applicationId,
        AccommodationDtos.DecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (request.status() != AccommodationApplicationStatus.REJECTED) {
            throw new IllegalArgumentException("Only a rejection decision can be submitted here");
        }
        AccommodationApplication application = applications.findByIdAndInstitutionIdForUpdate(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Housing application not found"));
        application.decide(AccommodationApplicationStatus.REJECTED, request.decisionNote().trim(), actorId);
        audit.record(actorId, "REJECT", "ACCOMMODATION_APPLICATION", applicationId.toString(),
            request.decisionNote().trim());
        return applicationDetails(application, institutionId);
    }

    @Transactional
    public AccommodationDtos.AllocationResponse allocate(UUID applicationId,
        AccommodationDtos.AllocationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        AccommodationApplication application = applications.findByIdAndInstitutionIdForUpdate(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Housing application not found"));
        if (application.getStatus() != AccommodationApplicationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending housing applications can be allocated");
        }
        if (request.checkOutDate().isBefore(request.checkInDate())) {
            throw new IllegalArgumentException("Check-out date cannot be before check-in date");
        }
        Student student = students.findByIdAndInstitutionIdForUpdate(application.getStudentId(), institutionId)
            .filter(row -> row.getStatus() == StudentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Active student not found"));
        ResidenceRoom room = rooms.findByIdAndInstitutionIdForUpdate(request.roomId(), institutionId)
            .filter(ResidenceRoom::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active room not found"));
        Residence residence = residences.findByIdAndInstitutionId(room.getResidenceId(), institutionId)
            .filter(Residence::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Room residence is not active"));
        if (application.getPreferredResidenceId() != null
            && !application.getPreferredResidenceId().equals(residence.getId())) {
            throw new IllegalArgumentException("The selected room is not in the student's preferred residence");
        }
        if (allocations.existsByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatusIn(
            institutionId, student.getId(), application.getAcademicPeriodId(), OCCUPYING_STATUSES)) {
            throw new IllegalArgumentException("Student already has an active room allocation for this period");
        }
        long occupied = occupiedCount(room, institutionId);
        if (occupied >= room.getCapacity()) {
            throw new IllegalArgumentException("Selected room has no available beds");
        }
        RoomAllocation allocation = new RoomAllocation(application.getId(), room.getId(), student.getId(),
            application.getAcademicPeriodId(), request.checkInDate(), request.checkOutDate(), actorId);
        allocation.assignInstitutionId(institutionId);
        allocations.save(allocation);
        application.decide(AccommodationApplicationStatus.APPROVED,
            "Room allocated: " + residence.getName() + " " + room.getRoomNumber(), actorId);
        audit.record(actorId, "ALLOCATE", "ROOM_ALLOCATION", allocation.getId().toString(),
            "Room " + room.getRoomNumber() + " allocated to " + student.getStudentNumber());
        return allocationResponse(allocation, student, period(application.getAcademicPeriodId(), institutionId),
            residence, room);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.AllocationResponse> allocations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return allocationResponses(allocations.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId), institutionId);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.AllocationHistoryResponse> allocationHistory(UUID allocationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        allocations.findByIdAndInstitutionId(allocationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        return audit.historyForResource("ROOM_ALLOCATION", allocationId.toString()).stream()
            .map(event -> new AccommodationDtos.AllocationHistoryResponse(
                event.id(), event.actorName(), event.action(), event.details(), event.occurredAt()))
            .toList();
    }

    @Transactional(readOnly = true)
    public AccommodationDtos.AllocationInvoiceResponse allocationInvoice(UUID allocationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RoomAllocation allocation = allocations.findByIdAndInstitutionId(allocationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        if (allocation.getInvoiceId() == null) return new AccommodationDtos.AllocationInvoiceResponse(null);
        return new AccommodationDtos.AllocationInvoiceResponse(finance.accommodationInvoice(
            allocation.getInvoiceId(), allocation.getStudentId(), allocation.getAcademicPeriodId()));
    }

    @Transactional
    public AccommodationDtos.AllocationInvoiceResponse linkAllocationInvoice(UUID allocationId, UUID invoiceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RoomAllocation allocation = allocations.findByIdAndInstitutionIdForUpdate(allocationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        FinanceDtos.InvoiceResponse invoice = finance.accommodationInvoice(
            invoiceId, allocation.getStudentId(), allocation.getAcademicPeriodId());
        if (invoice.status() == InvoiceStatus.VOID) {
            throw new IllegalArgumentException("A void invoice cannot be linked to an accommodation allocation");
        }
        if (invoiceId.equals(allocation.getInvoiceId())) {
            return new AccommodationDtos.AllocationInvoiceResponse(invoice);
        }
        if (allocations.existsByInstitutionIdAndInvoiceId(institutionId, invoiceId)) {
            throw new IllegalArgumentException("Invoice is already linked to another room allocation");
        }

        UUID previousInvoiceId = allocation.getInvoiceId();
        allocation.linkInvoice(invoiceId);
        allocations.save(allocation);
        audit.record(actorId(), previousInvoiceId == null ? "LINK_INVOICE" : "RELINK_INVOICE",
            "ROOM_ALLOCATION", allocationId.toString(),
            previousInvoiceId == null
                ? "Linked finance invoice " + invoice.invoiceNumber()
                : "Re-linked finance invoice from " + previousInvoiceId + " to " + invoice.invoiceNumber());
        return new AccommodationDtos.AllocationInvoiceResponse(invoice);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.AllocationResponse> studentAllocations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        return allocationResponses(allocations.findAllByInstitutionIdAndStudentIdOrderByCreatedAtDesc(
            institutionId, student.getId()), institutionId);
    }

    @Transactional
    public AccommodationDtos.AllocationResponse checkIn(UUID allocationId) {
        return updateAllocationStatus(allocationId, true);
    }

    @Transactional
    public AccommodationDtos.AllocationResponse checkOut(UUID allocationId) {
        return updateAllocationStatus(allocationId, false);
    }

    @Transactional(readOnly = true)
    public List<AccommodationDtos.MaintenanceResponse> maintenanceRequests() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<MaintenanceRequest> rows = maintenance.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        return maintenanceResponses(rows, institutionId);
    }

    @Transactional
    public AccommodationDtos.MaintenanceResponse createMaintenanceRequest(
        AccommodationDtos.MaintenanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ResidenceRoom room = rooms.findByIdAndInstitutionId(request.roomId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room not found"));
        MaintenanceRequest row = new MaintenanceRequest(room.getId(), request.title().trim(),
            request.description().trim(), request.priority(), actorId);
        row.assignInstitutionId(institutionId);
        maintenance.save(row);
        audit.record(actorId, "CREATE", "ACCOMMODATION_MAINTENANCE", row.getId().toString(),
            "Maintenance request created for room " + room.getRoomNumber());
        Residence residence = residences.findByIdAndInstitutionId(room.getResidenceId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Room residence is missing from this institution"));
        return maintenanceResponse(row, residence, room);
    }

    @Transactional
    public AccommodationDtos.MaintenanceResponse updateMaintenanceStatus(UUID requestId,
        AccommodationDtos.MaintenanceStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        MaintenanceRequest row = maintenance.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Maintenance request not found"));
        row.updateStatus(request.status(), request.resolutionNote() == null
            ? null : request.resolutionNote().trim());
        audit.record(actorId, request.status().name(), "ACCOMMODATION_MAINTENANCE", requestId.toString(),
            request.resolutionNote() == null ? "Maintenance request status updated" : request.resolutionNote().trim());
        ResidenceRoom room = rooms.findByIdAndInstitutionId(row.getRoomId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Maintenance room is missing from this institution"));
        Residence residence = residences.findByIdAndInstitutionId(room.getResidenceId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Maintenance residence is missing from this institution"));
        return maintenanceResponse(row, residence, room);
    }

    private AccommodationDtos.ApplicationResponse createApplication(Student student, AcademicPeriod period,
        Residence preferred, String requestNote, UUID institutionId, UUID actorId) {
        if (applications.existsByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, student.getId(), period.getId())) {
            throw new IllegalArgumentException("Student already has a housing application for this academic period");
        }
        String reference = "HOU-" + LocalDate.now().getYear() + "-"
            + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        AccommodationApplication application = new AccommodationApplication(reference, student.getId(),
            period.getId(), preferred == null ? null : preferred.getId(), requestNote.trim());
        application.assignInstitutionId(institutionId);
        applications.save(application);
        audit.record(actorId, "SUBMIT", "ACCOMMODATION_APPLICATION", application.getId().toString(),
            "Housing application " + reference + " submitted");
        return applicationResponse(application, student, period, preferred, null, null);
    }

    private AccommodationDtos.ApplicationResponse applicationDetails(AccommodationApplication application,
        UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(application.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Housing application student is missing from this institution"));
        Residence preferred = application.getPreferredResidenceId() == null ? null
            : residences.findByIdAndInstitutionId(application.getPreferredResidenceId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Preferred residence is missing from this institution"));
        RoomAllocation allocation = allocations.findByInstitutionIdAndApplicationId(institutionId, application.getId())
            .orElse(null);
        ResidenceRoom room = allocation == null ? null
            : rooms.findByIdAndInstitutionId(allocation.getRoomId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Allocated room is missing from this institution"));
        return applicationResponse(application, student, period(application.getAcademicPeriodId(), institutionId),
            preferred, allocation, room);
    }

    private AccommodationDtos.ApplicationResponse applicationResponse(AccommodationApplication application,
        Student student, AcademicPeriod period, Residence preferred, RoomAllocation allocation, ResidenceRoom room) {
        return new AccommodationDtos.ApplicationResponse(application.getId(), application.getReference(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            period.getId(), period.getAcademicYear(), period.getSemester().name(),
            preferred == null ? null : preferred.getId(), preferred == null ? null : preferred.getName(),
            application.getRequestNote(), application.getStatus(), application.getDecisionNote(),
            application.getCreatedAt(), application.getReviewedAt(),
            allocation == null ? null : allocation.getId(), room == null ? null : room.getId(),
            room == null ? null : room.getRoomNumber());
    }

    private List<AccommodationDtos.ApplicationResponse> applicationResponses(
        List<AccommodationApplication> rows, UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(AccommodationApplication::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<UUID, AcademicPeriod> periodById = periodMap(rows.stream()
            .map(AccommodationApplication::getAcademicPeriodId).toList(), institutionId);
        Map<UUID, Residence> residenceById = residenceMap(rows.stream()
            .map(AccommodationApplication::getPreferredResidenceId).filter(id -> id != null).toList(), institutionId);
        Set<UUID> applicationIds = rows.stream().map(AccommodationApplication::getId).collect(Collectors.toSet());
        Map<UUID, RoomAllocation> allocationByApplication = allocations
            .findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(allocation -> applicationIds.contains(allocation.getApplicationId()))
            .collect(Collectors.toMap(RoomAllocation::getApplicationId, Function.identity(), (first, ignored) -> first));
        Map<UUID, ResidenceRoom> roomById = roomMap(allocationByApplication.values().stream()
            .map(RoomAllocation::getRoomId).toList(), institutionId);
        return rows.stream().map(application -> {
            Student student = requireMapped(studentById, application.getStudentId(), "application student");
            AcademicPeriod period = requireMapped(periodById, application.getAcademicPeriodId(), "application period");
            Residence preferred = application.getPreferredResidenceId() == null ? null
                : requireMapped(residenceById, application.getPreferredResidenceId(), "preferred residence");
            RoomAllocation allocation = allocationByApplication.get(application.getId());
            ResidenceRoom room = allocation == null ? null
                : requireMapped(roomById, allocation.getRoomId(), "allocated room");
            return applicationResponse(application, student, period, preferred, allocation, room);
        }).toList();
    }

    private List<AccommodationDtos.AllocationResponse> allocationResponses(List<RoomAllocation> rows,
        UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(RoomAllocation::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<UUID, AcademicPeriod> periodById = periodMap(rows.stream()
            .map(RoomAllocation::getAcademicPeriodId).toList(), institutionId);
        Map<UUID, ResidenceRoom> roomById = roomMap(rows.stream().map(RoomAllocation::getRoomId).toList(), institutionId);
        Map<UUID, Residence> residenceById = residenceMap(roomById.values().stream()
            .map(ResidenceRoom::getResidenceId).toList(), institutionId);
        return rows.stream().map(allocation -> allocationResponse(allocation,
            requireMapped(studentById, allocation.getStudentId(), "allocation student"),
            requireMapped(periodById, allocation.getAcademicPeriodId(), "allocation period"),
            requireMapped(residenceById,
                requireMapped(roomById, allocation.getRoomId(), "allocation room").getResidenceId(),
                "allocation residence"),
            requireMapped(roomById, allocation.getRoomId(), "allocation room"))).toList();
    }

    private AccommodationDtos.AllocationResponse allocationResponse(RoomAllocation allocation, Student student,
        AcademicPeriod period, Residence residence, ResidenceRoom room) {
        return new AccommodationDtos.AllocationResponse(allocation.getId(), allocation.getApplicationId(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            period.getId(), period.getAcademicYear(), residence.getId(), residence.getName(), room.getId(),
            room.getRoomNumber(), allocation.getCheckInDate(), allocation.getCheckOutDate(),
            allocation.getStatus(), allocation.getCreatedAt());
    }

    private AccommodationDtos.RoomResponse roomResponse(ResidenceRoom room, Residence residence, long occupied) {
        return new AccommodationDtos.RoomResponse(room.getId(), residence.getId(), residence.getName(),
            room.getRoomNumber(), room.getRoomType(), room.getCapacity(), occupied,
            Math.max(0, room.getCapacity() - occupied), room.getFeePerPeriod(), room.getCurrency(), room.isActive());
    }

    private List<AccommodationDtos.RoomResponse> roomResponses(List<ResidenceRoom> rows, UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, Residence> residenceById = residenceMap(rows.stream()
            .map(ResidenceRoom::getResidenceId).distinct().toList(), institutionId);
        Map<UUID, Long> occupiedByRoom = occupancyCounts(institutionId);
        return rows.stream().map(room -> roomResponse(room,
            requireMapped(residenceById, room.getResidenceId(), "room residence"),
            occupiedByRoom.getOrDefault(room.getId(), 0L))).toList();
    }

    private AccommodationDtos.ResidenceResponse residenceResponse(Residence residence, UUID institutionId) {
        List<ResidenceRoom> residenceRooms = rooms.findAllByInstitutionIdAndResidenceIdInOrderByRoomNumberAsc(
            institutionId, List.of(residence.getId()));
        List<ResidenceRoom> activeRooms = residenceRooms.stream().filter(ResidenceRoom::isActive).toList();
        Map<UUID, Long> occupiedByRoom = occupancyCounts(institutionId);
        long beds = activeRooms.stream().mapToLong(ResidenceRoom::getCapacity).sum();
        long occupied = activeRooms.stream().mapToLong(room -> occupiedByRoom.getOrDefault(room.getId(), 0L)).sum();
        return new AccommodationDtos.ResidenceResponse(residence.getId(), residence.getCode(),
            residence.getName(), residence.getLocation(), residence.isActive(), beds, occupied,
            Math.max(0, beds - occupied), residenceRooms.size());
    }

    private List<AccommodationDtos.MaintenanceResponse> maintenanceResponses(List<MaintenanceRequest> rows,
        UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, ResidenceRoom> roomById = roomMap(rows.stream().map(MaintenanceRequest::getRoomId).toList(), institutionId);
        Map<UUID, Residence> residenceById = residenceMap(roomById.values().stream()
            .map(ResidenceRoom::getResidenceId).toList(), institutionId);
        return rows.stream().map(row -> {
            ResidenceRoom room = requireMapped(roomById, row.getRoomId(), "maintenance room");
            return maintenanceResponse(row, requireMapped(residenceById, room.getResidenceId(), "maintenance residence"), room);
        }).toList();
    }

    private AccommodationDtos.MaintenanceResponse maintenanceResponse(MaintenanceRequest row,
        Residence residence, ResidenceRoom room) {
        return new AccommodationDtos.MaintenanceResponse(row.getId(), room.getId(), residence.getName(),
            room.getRoomNumber(), row.getTitle(), row.getDescription(), row.getPriority(), row.getStatus(),
            row.getCreatedAt(), row.getResolutionNote(), row.getResolvedAt());
    }

    private AccommodationDtos.AllocationResponse updateAllocationStatus(UUID allocationId, boolean checkIn) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        RoomAllocation allocation = allocations.findByIdAndInstitutionIdForUpdate(allocationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        if (checkIn && LocalDate.now().isBefore(allocation.getCheckInDate())) {
            throw new IllegalArgumentException("Resident cannot check in before the allocated check-in date");
        }
        if (checkIn) allocation.checkIn();
        else allocation.checkOut();
        audit.record(actorId, checkIn ? "CHECK_IN" : "CHECK_OUT", "ROOM_ALLOCATION", allocationId.toString(),
            checkIn ? "Resident checked in" : "Resident checked out");
        Student student = students.findByIdAndInstitutionId(allocation.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Allocation student is missing from this institution"));
        ResidenceRoom room = rooms.findByIdAndInstitutionId(allocation.getRoomId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Allocation room is missing from this institution"));
        Residence residence = residences.findByIdAndInstitutionId(room.getResidenceId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Allocation residence is missing from this institution"));
        return allocationResponse(allocation, student, period(allocation.getAcademicPeriodId(), institutionId),
            residence, room);
    }

    private long occupiedCount(ResidenceRoom room, UUID institutionId) {
        return allocations.findAllByInstitutionIdAndRoomIdAndStatusIn(
            institutionId, room.getId(), OCCUPYING_STATUSES).size();
    }

    private Map<UUID, Long> occupancyCounts(UUID institutionId) {
        return allocations.findAllByInstitutionIdAndStatusIn(institutionId, OCCUPYING_STATUSES).stream()
            .collect(Collectors.groupingBy(RoomAllocation::getRoomId, Collectors.counting()));
    }

    private AcademicPeriod activePeriod(UUID periodId, UUID institutionId) {
        return periods.findByIdAndInstitutionId(periodId, institutionId)
            .filter(AcademicPeriod::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active academic period not found"));
    }

    private AcademicPeriod period(UUID periodId, UUID institutionId) {
        return periods.findByIdAndInstitutionId(periodId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Academic period is missing from this institution"));
    }

    private Residence preferredResidence(UUID residenceId, UUID institutionId) {
        return residenceId == null ? null : residences.findByIdAndInstitutionId(residenceId, institutionId)
            .filter(Residence::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Preferred active residence not found"));
    }

    private Map<UUID, AcademicPeriod> periodMap(Collection<UUID> ids, UUID institutionId) {
        return periods.findAllByInstitutionId(institutionId).stream().filter(period -> ids.contains(period.getId()))
            .collect(Collectors.toMap(AcademicPeriod::getId, Function.identity()));
    }

    private Map<UUID, Residence> residenceMap(Collection<UUID> ids, UUID institutionId) {
        return residences.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .filter(residence -> ids.contains(residence.getId()))
            .collect(Collectors.toMap(Residence::getId, Function.identity()));
    }

    private Map<UUID, ResidenceRoom> roomMap(Collection<UUID> ids, UUID institutionId) {
        return rooms.findAllByInstitutionIdOrderByRoomNumberAsc(institutionId).stream()
            .filter(room -> ids.contains(room.getId()))
            .collect(Collectors.toMap(ResidenceRoom::getId, Function.identity()));
    }

    private <T> T requireMapped(Map<UUID, T> values, UUID id, String label) {
        T value = values.get(id);
        if (value == null) throw new IllegalStateException("Accommodation " + label + " is missing from this institution");
        return value;
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }
}
