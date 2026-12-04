package com.server.TIMS.accommodation.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.accommodation.api.AccommodationExtensionDtos;
import com.server.TIMS.accommodation.domain.RoomAllocation;
import com.server.TIMS.accommodation.domain.RoomAllocationStatus;
import com.server.TIMS.accommodation.repository.RoomAllocationRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AccommodationExtensionService {
    private static final TypeReference<List<AccommodationExtensionDtos.InventoryItemRequest>> INVENTORY_TYPE =
        new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final RoomAllocationRepository allocations;
    private final FinanceService finance;
    private final AuditService audit;

    public AccommodationExtensionService(JdbcTemplate jdbc, ObjectMapper objectMapper,
                                         RoomAllocationRepository allocations, FinanceService finance,
                                         AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.allocations = allocations;
        this.finance = finance;
        this.audit = audit;
    }

    @Transactional
    public AccommodationExtensionDtos.InspectionResponse inspect(UUID allocationId,
        AccommodationExtensionDtos.InspectionRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        RoomAllocation allocation = allocations.findByIdAndInstitutionIdForUpdate(allocationId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        String type = request.inspectionType().toUpperCase(Locale.ROOT);
        if (type.equals("CHECK_IN") && allocation.getStatus() == RoomAllocationStatus.CHECKED_OUT) {
            throw new IllegalArgumentException("A checked-out allocation cannot be inspected for check-in");
        }
        if (type.equals("CHECK_OUT") && allocation.getStatus() != RoomAllocationStatus.CHECKED_OUT) {
            throw new IllegalArgumentException("Check the resident out before submitting the departure inventory");
        }
        if (request.inventory().stream().map(row -> row.item().trim().toLowerCase(Locale.ROOT)).distinct().count()
            != request.inventory().size()) {
            throw new IllegalArgumentException("Inventory item names must be unique within an inspection");
        }
        Integer prior = jdbc.queryForObject("""
            select count(*) from accommodation_room_inspections
            where institution_id = ? and allocation_id = ? and inspection_type = ?
            """, Integer.class, tenant.toString(), allocationId.toString(), type);
        if (prior != null && prior > 0) throw new IllegalArgumentException("This inspection has already been recorded");
        if (type.equals("CHECK_IN") && request.damageCharges() != null && !request.damageCharges().isEmpty()) {
            throw new IllegalArgumentException("Damage charges can only be billed at check-out");
        }

        List<AccommodationExtensionDtos.InventoryItemRequest> baseline = List.of();
        if (type.equals("CHECK_OUT")) {
            baseline = loadCheckInInventory(tenant, allocationId);
            Map<String, String> conditions = new HashMap<>();
            baseline.forEach(item -> conditions.put(item.item().trim().toLowerCase(Locale.ROOT),
                item.condition().toUpperCase(Locale.ROOT)));
            List<AccommodationExtensionDtos.DamageChargeRequest> charges = safeCharges(request.damageCharges());
            if (charges.stream().map(charge -> charge.item().trim().toLowerCase(Locale.ROOT)).distinct().count()
                != charges.size()) {
                throw new IllegalArgumentException("Only one damage charge can be submitted per inventory item");
            }
            for (AccommodationExtensionDtos.DamageChargeRequest charge : charges) {
                String condition = request.inventory().stream()
                    .filter(item -> item.item().trim().equalsIgnoreCase(charge.item().trim()))
                    .map(item -> item.condition().toUpperCase(Locale.ROOT)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Damage charge item is not in the check-out inventory"));
                if (!condition.equals("DAMAGED") && !condition.equals("MISSING")) {
                    throw new IllegalArgumentException("Only damaged or missing check-out items may be billed");
                }
                String initial = conditions.get(charge.item().trim().toLowerCase(Locale.ROOT));
                if (initial == null) {
                    throw new IllegalArgumentException("Damage charge item was not recorded at check-in");
                }
                if ("DAMAGED".equals(initial) || "MISSING".equals(initial)) {
                    throw new IllegalArgumentException("Pre-existing damage cannot be charged again");
                }
            }
        }

        UUID inspectionId = UUID.randomUUID();
        Instant inspectedAt = Instant.now();
        String checklist = json(request.inventory());
        jdbc.update("""
            insert into accommodation_room_inspections
              (id, institution_id, allocation_id, inspection_type, checklist_json, inspected_by, inspected_at)
            values (?, ?, ?, ?, ?, ?, ?)
            """, inspectionId.toString(), tenant.toString(), allocationId.toString(), type,
            checklist, actor.toString(), inspectedAt);
        for (AccommodationExtensionDtos.DamageChargeRequest charge : safeCharges(request.damageCharges())) {
            UUID chargeId = UUID.randomUUID();
            String currency = charge.currency().toUpperCase(Locale.ROOT);
            jdbc.update("""
                insert into accommodation_damage_charges
                  (id, institution_id, allocation_id, student_id, description, amount, currency, billed_by)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """, chargeId.toString(), tenant.toString(), allocationId.toString(),
                allocation.getStudentId().toString(), charge.description().trim(),
                charge.amount(), currency, actor.toString());
            finance.postAccommodationDamage(tenant, allocation.getStudentId(), currency, charge.amount(),
                chargeId, "Accommodation damage: " + charge.description().trim());
        }
        audit.record(actor, "ROOM_" + type, "ROOM_ALLOCATION", allocationId.toString(),
            "Room inventory inspection recorded; damage charges=" + safeCharges(request.damageCharges()).size());
        return new AccommodationExtensionDtos.InspectionResponse(inspectionId, allocationId, type,
            checklist, actor, inspectedAt);
    }

    @Transactional(readOnly = true)
    public List<AccommodationExtensionDtos.InspectionResponse> inspections(UUID allocationId) {
        UUID tenant = TenantContext.requireInstitutionId();
        allocations.findByIdAndInstitutionId(allocationId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Room allocation not found"));
        return jdbc.query("""
            select id, allocation_id, inspection_type, checklist_json, inspected_by, inspected_at
            from accommodation_room_inspections
            where institution_id = ? and allocation_id = ? order by inspected_at
            """, (rs, rowNum) -> new AccommodationExtensionDtos.InspectionResponse(
                UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("allocation_id")),
                rs.getString("inspection_type"), rs.getString("checklist_json"),
                UUID.fromString(rs.getString("inspected_by")), rs.getTimestamp("inspected_at").toInstant()),
            tenant.toString(), allocationId.toString());
    }

    private List<AccommodationExtensionDtos.InventoryItemRequest> loadCheckInInventory(UUID tenant, UUID allocationId) {
        String checklist = jdbc.query("""
            select checklist_json from accommodation_room_inspections
            where institution_id = ? and allocation_id = ? and inspection_type = 'CHECK_IN'
            """, rs -> rs.next() ? rs.getString(1) : null, tenant.toString(), allocationId.toString());
        if (checklist == null) throw new IllegalArgumentException("A check-in inventory must exist before check-out");
        try {
            return objectMapper.readValue(checklist, INVENTORY_TYPE);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored room inventory is invalid", e);
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not encode room inventory", e);
        }
    }

    private List<AccommodationExtensionDtos.DamageChargeRequest> safeCharges(
        List<AccommodationExtensionDtos.DamageChargeRequest> charges) {
        return charges == null ? List.of() : charges;
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails tenantUser) {
            return tenantUser.getUserId();
        }
        throw new IllegalStateException("Authenticated tenant user is required");
    }
}
