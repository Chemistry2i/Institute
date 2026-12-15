package com.server.TIMS.procurement.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.procurement.domain.AssetAssignment;
import com.server.TIMS.procurement.domain.ProcurementAsset;
import com.server.TIMS.procurement.domain.ProcurementAssetDepreciation;
import com.server.TIMS.procurement.domain.ProcurementAssetDisposal;
import com.server.TIMS.procurement.domain.ProcurementAssetHandover;
import com.server.TIMS.procurement.domain.ProcurementAssetMaintenance;
import com.server.TIMS.procurement.repository.AssetAssignmentRepository;
import com.server.TIMS.procurement.repository.ProcurementAssetDepreciationRepository;
import com.server.TIMS.procurement.repository.ProcurementAssetDisposalRepository;
import com.server.TIMS.procurement.repository.ProcurementAssetHandoverRepository;
import com.server.TIMS.procurement.repository.ProcurementAssetMaintenanceRepository;
import com.server.TIMS.procurement.repository.ProcurementAssetRepository;
import com.server.TIMS.security.TenantContext;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.util.Map;
import java.util.List;
import java.util.UUID;

@Service
public class AssetLifecycleService {
    private final ProcurementAssetRepository assets;
    private final ProcurementAssetMaintenanceRepository maintenance;
    private final ProcurementAssetDepreciationRepository depreciation;
    private final ProcurementAssetHandoverRepository handovers;
    private final ProcurementAssetDisposalRepository disposals;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository users;
    private final AssetAssignmentRepository assignments;
    private final AuditService audit;

    public AssetLifecycleService(
        ProcurementAssetRepository assets, ProcurementAssetMaintenanceRepository maintenance,
        ProcurementAssetDepreciationRepository depreciation, ProcurementAssetHandoverRepository handovers,
        ProcurementAssetDisposalRepository disposals, StaffProfileRepository staffProfiles,
        UserAccountRepository users, AssetAssignmentRepository assignments, AuditService audit
    ) {
        this.assets = assets;
        this.maintenance = maintenance;
        this.depreciation = depreciation;
        this.handovers = handovers;
        this.disposals = disposals;
        this.staffProfiles = staffProfiles;
        this.users = users;
        this.assignments = assignments;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<MaintenanceResponse> maintenance(UUID assetId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireAsset(assetId, institutionId);
        return maintenance.findAllByInstitutionIdAndAssetIdOrderByDueOnDesc(institutionId, assetId).stream()
            .map(this::maintenanceResponse).toList();
    }

    @Transactional
    public MaintenanceResponse scheduleMaintenance(UUID assetId, MaintenanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = requireAsset(assetId, institutionId);
        if (asset.getStatus() == ProcurementAsset.Status.DISPOSED) {
            throw new IllegalArgumentException("Disposed assets cannot receive new maintenance");
        }
        UUID actorId = actorId(institutionId);
        if (request.cost() != null && request.cost().signum() < 0) {
            throw new IllegalArgumentException("Maintenance cost cannot be negative");
        }
        ProcurementAssetMaintenance record = new ProcurementAssetMaintenance(assetId,
            request.type().trim().toUpperCase(), request.description().trim(), request.dueOn(),
            request.cost(), actorId);
        record.assignInstitutionId(institutionId);
        maintenance.save(record);
        audit.record(actorId, "SCHEDULE_MAINTENANCE", "PROCUREMENT_ASSET", assetId.toString(),
            "Preventive maintenance scheduled for " + request.dueOn());
        return maintenanceResponse(record);
    }

    @Transactional
    public MaintenanceResponse completeMaintenance(UUID maintenanceId, CompletionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAssetMaintenance record = maintenance.findByIdAndInstitutionId(maintenanceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Maintenance record not found"));
        record.complete(request.completedOn(), request.actualCost());
        audit.record(actorId(institutionId), "COMPLETE_MAINTENANCE", "ASSET_MAINTENANCE",
            maintenanceId.toString(), "Preventive maintenance completed");
        return maintenanceResponse(record);
    }

    @Transactional
    public DepreciationResponse calculateDepreciation(UUID assetId, DepreciationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = requireAsset(assetId, institutionId);
        if (request.usefulLifeYears() < 1 || request.usefulLifeYears() > 100) {
            throw new IllegalArgumentException("Useful life must be between 1 and 100 years");
        }
        BigDecimal residual = request.residualValue() == null ? BigDecimal.ZERO : request.residualValue();
        if (residual.signum() < 0 || residual.compareTo(asset.getAcquisitionCost()) > 0) {
            throw new IllegalArgumentException("Residual value must be between zero and acquisition cost");
        }
        LocalDate through = request.calculatedThrough() == null ? LocalDate.now() : request.calculatedThrough();
        if (through.isBefore(asset.getAcquiredOn()) || through.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Depreciation date must be between acquisition and today");
        }
        long months = Math.max(0, ChronoUnit.MONTHS.between(
            asset.getAcquiredOn().withDayOfMonth(1), through.withDayOfMonth(1)));
        BigDecimal depreciable = asset.getAcquisitionCost().subtract(residual);
        BigDecimal accumulated = depreciable.multiply(BigDecimal.valueOf(months))
            .divide(BigDecimal.valueOf((long) request.usefulLifeYears() * 12), 4, RoundingMode.HALF_UP)
            .min(depreciable);
        BigDecimal bookValue = asset.getAcquisitionCost().subtract(accumulated).max(residual);
        ProcurementAssetDepreciation record = depreciation
            .findByInstitutionIdAndAssetIdAndCalculatedThrough(institutionId, assetId, through)
            .orElseGet(() -> {
                ProcurementAssetDepreciation created = new ProcurementAssetDepreciation(assetId,
                    request.usefulLifeYears(), residual, through, accumulated, bookValue);
                created.assignInstitutionId(institutionId);
                return created;
            });
        record.update(request.usefulLifeYears(), residual, accumulated, bookValue);
        record = depreciation.save(record);
        audit.record(actorId(institutionId), "CALCULATE_DEPRECIATION", "PROCUREMENT_ASSET",
            assetId.toString(), "Straight-line depreciation calculated through " + through);
        return new DepreciationResponse(record.getId(), assetId, record.getUsefulLifeYears(),
            record.getResidualValue(), record.getCalculatedThrough(), record.getAccumulatedDepreciation(),
            record.getNetBookValue(), record.getDepreciationMethod());
    }

    @Transactional
    public HandoverResponse handover(UUID assetId, HandoverRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = assets.findByIdAndInstitutionIdForUpdate(assetId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
        UUID actorId = actorId(institutionId);
        var recipient = staffProfiles.findByAccountIdAndInstitutionId(request.toAccountId(), institutionId)
            .filter(profile -> profile.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("An active staff custodian is required"));
        UUID previous = asset.getAssignedTo();
        if (request.toAccountId().equals(previous)) {
            throw new IllegalArgumentException("The selected staff member is already the asset custodian");
        }
        asset.assignCustodian(recipient.getAccountId());
        ProcurementAssetHandover handover = new ProcurementAssetHandover(assetId, previous,
            recipient.getAccountId(), actorId, request.reason().trim());
        handover.assignInstitutionId(institutionId);
        handovers.save(handover);
        audit.record(actorId, "ASSET_CUSTODIAN_HANDOVER", "PROCUREMENT_ASSET", assetId.toString(),
            "Asset custodian changed to " + recipient.getEmployeeNumber());
        return new HandoverResponse(assetId, previous, recipient.getAccountId(), java.time.Instant.now());
    }

    @Transactional
    public DisposalResponse requestDisposal(UUID assetId, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = requireAsset(assetId, institutionId);
        if (asset.getStatus() == ProcurementAsset.Status.DISPOSED) {
            throw new IllegalArgumentException("Asset is already disposed");
        }
        ProcurementAssetDisposal request = new ProcurementAssetDisposal(assetId, actorId(institutionId), reason.trim());
        request.assignInstitutionId(institutionId);
        request = disposals.save(request);
        audit.record(actorId(institutionId), "REQUEST_ASSET_DISPOSAL", "PROCUREMENT_ASSET",
            assetId.toString(), "Asset disposal approval requested");
        return disposalResponse(request);
    }

    @Transactional
    public DisposalResponse decideDisposal(UUID disposalId, boolean approved) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAssetDisposal request = disposals.findByIdAndInstitutionId(disposalId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset disposal request not found"));
        UUID actorId = actorId(institutionId);
        request.decide(actorId, approved);
        if (approved) {
            ProcurementAsset asset = assets.findByIdAndInstitutionIdForUpdate(request.getAssetId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
            asset.setStatus(ProcurementAsset.Status.DISPOSED);
        }
        audit.record(actorId, approved ? "APPROVE_ASSET_DISPOSAL" : "REJECT_ASSET_DISPOSAL",
            "PROCUREMENT_ASSET", request.getAssetId().toString(), "Asset disposal decision recorded");
        return disposalResponse(request);
    }

    @Transactional(readOnly = true)
    public QrTagResponse qrTag(UUID assetId) {
        ProcurementAsset asset = requireAsset(assetId, TenantContext.requireInstitutionId());
        return new QrTagResponse(asset.getAssetTag(), "TIMS-ASSET:" + asset.getId() + ":" + asset.getAssetTag());
    }

    @Transactional(readOnly = true)
    public byte[] qrPng(UUID assetId) {
        QrTagResponse tag = qrTag(assetId);
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(tag.qrPayload(), BarcodeFormat.QR_CODE,
                360, 360, Map.of(EncodeHintType.MARGIN, 2, EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
            BufferedImage image = new BufferedImage(matrix.getWidth(), matrix.getHeight(), BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < matrix.getWidth(); x++) {
                for (int y = 0; y < matrix.getHeight(); y++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (!ImageIO.write(image, "PNG", output)) throw new IllegalStateException("PNG encoder is unavailable");
                return output.toByteArray();
            }
        } catch (WriterException | IOException exception) {
            throw new IllegalStateException("Asset QR tag could not be generated", exception);
        }
    }

    private ProcurementAsset requireAsset(UUID id, UUID institutionId) {
        return assets.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
    }

    private UUID actorId(UUID institutionId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
    }

    private MaintenanceResponse maintenanceResponse(ProcurementAssetMaintenance record) {
        return new MaintenanceResponse(record.getId(), record.getAssetId(), record.getMaintenanceType(),
            record.getDescription(), record.getDueOn(), record.getCompletedOn(), record.getCost(), record.getStatus());
    }

    @Transactional
    public AssignmentResponse assignAsset(UUID assetId, AssignRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementAsset asset = assets.findByIdAndInstitutionIdForUpdate(assetId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset not found"));
        if (asset.getStatus() == ProcurementAsset.Status.DISPOSED) {
            throw new IllegalArgumentException("Disposed assets cannot be assigned");
        }
        if (assignments.existsByInstitutionIdAndAssetIdAndStatus(institutionId, assetId, "ASSIGNED")) {
            throw new IllegalArgumentException("Asset already has an active custodian assignment; return it first");
        }
        // If the custodian is a staff member, they must be active; student custodians are accepted by ID.
        staffProfiles.findByAccountIdAndInstitutionId(request.custodianId(), institutionId)
            .ifPresent(profile -> {
                if (profile.getEmploymentStatus() != StaffEmploymentStatus.ACTIVE) {
                    throw new IllegalArgumentException("Asset custodian staff member is not active");
                }
            });
        UUID departmentId = request.departmentId() != null ? request.departmentId() : asset.getDepartmentId();
        AssetAssignment assignment = new AssetAssignment(assetId, request.custodianId(), departmentId);
        assignment.assignInstitutionId(institutionId);
        assignment = assignments.save(assignment);
        asset.assignCustodian(request.custodianId());
        audit.record(actorId(institutionId), "ASSET_ASSIGNED", "PROCUREMENT_ASSET", assetId.toString(),
            "Asset assigned to custodian " + request.custodianId());
        return assignmentResponse(assignment);
    }

    @Transactional
    public AssignmentResponse returnAsset(UUID assignmentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AssetAssignment assignment = assignments.findByIdAndInstitutionId(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Asset assignment not found"));
        assignment.returnAsset();
        assets.findByIdAndInstitutionIdForUpdate(assignment.getAssetId(), institutionId).ifPresent(asset -> {
            if (assignment.getCustodianId() != null && assignment.getCustodianId().equals(asset.getAssignedTo())) {
                asset.assignCustodian(null);
            }
        });
        audit.record(actorId(institutionId), "ASSET_RETURNED", "PROCUREMENT_ASSET", assignment.getAssetId().toString(),
            "Asset returned from assignment " + assignmentId);
        return assignmentResponse(assignment);
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> assignments(UUID assetId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AssetAssignment> rows = assetId != null
            ? assignments.findAllByInstitutionIdAndAssetIdOrderByAssignedAtDesc(institutionId, assetId)
            : assignments.findAllByInstitutionIdOrderByAssignedAtDesc(institutionId);
        return rows.stream().map(this::assignmentResponse).toList();
    }

    private AssignmentResponse assignmentResponse(AssetAssignment row) {
        return new AssignmentResponse(row.getId(), row.getAssetId(), row.getCustodianId(), row.getDepartmentId(),
            row.getAssignedAt(), row.getReturnedAt(), row.getStatus());
    }

    private DisposalResponse disposalResponse(ProcurementAssetDisposal request) {
        return new DisposalResponse(request.getId(), request.getAssetId(), request.getReason(),
            request.getStatus(), request.getCreatedAt());
    }

    public record MaintenanceRequest(String type, String description, LocalDate dueOn, BigDecimal cost) {}
    public record CompletionRequest(LocalDate completedOn, BigDecimal actualCost) {}
    public record DepreciationRequest(int usefulLifeYears, BigDecimal residualValue, LocalDate calculatedThrough) {}
    public record HandoverRequest(UUID toAccountId, String reason) {}
    public record MaintenanceResponse(UUID id, UUID assetId, String type, String description, LocalDate dueOn,
        LocalDate completedOn, BigDecimal cost, String status) {}
    public record DepreciationResponse(UUID id, UUID assetId, int usefulLifeYears, BigDecimal residualValue,
        LocalDate calculatedThrough, BigDecimal accumulatedDepreciation, BigDecimal netBookValue, String method) {}
    public record HandoverResponse(UUID assetId, UUID fromAccountId, UUID toAccountId, java.time.Instant handedOverAt) {}
    public record DisposalResponse(UUID id, UUID assetId, String reason, String status, java.time.Instant createdAt) {}
    public record AssignRequest(UUID custodianId, UUID departmentId) {}
    public record AssignmentResponse(UUID id, UUID assetId, UUID custodianId, UUID departmentId,
        java.time.LocalDateTime assignedAt, java.time.LocalDateTime returnedAt, String status) {}
    public record QrTagResponse(String assetTag, String qrPayload) {}
}
