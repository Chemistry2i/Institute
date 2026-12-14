package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffTrainingDtos;
import com.server.TIMS.identity.domain.StaffTrainingRecord;
import com.server.TIMS.identity.domain.StaffTrainingRequest;
import com.server.TIMS.identity.domain.TrainingRequestStatus;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffTrainingRecordRepository;
import com.server.TIMS.identity.repository.StaffTrainingRequestRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class Check5StaffTrainingService {
    private final StaffTrainingRequestRepository trainingRequests;
    private final StaffTrainingRecordRepository trainingRecords;
    private final StaffProfileRepository profiles;
    private final AuditService audit;

    public Check5StaffTrainingService(StaffTrainingRequestRepository trainingRequests,
                                      StaffTrainingRecordRepository trainingRecords,
                                      StaffProfileRepository profiles,
                                      AuditService audit) {
        this.trainingRequests = trainingRequests;
        this.trainingRecords = trainingRecords;
        this.profiles = profiles;
        this.audit = audit;
    }

    @Transactional
    public StaffTrainingDtos.TrainingRequestResponse createTrainingRequest(UUID accountId,
            StaffTrainingDtos.TrainingRequestCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("Training end date cannot be before start date");
        }
        StaffTrainingRequest entity = new StaffTrainingRequest(accountId, request.trainingTitle().trim(),
            request.provider() != null ? request.provider().trim() : null,
            request.startDate(), request.endDate(), request.cost(), request.currency().trim().toUpperCase(), actorId);
        entity.assignInstitutionId(institutionId);
        trainingRequests.save(entity);
        audit.record(actorId, "CREATE_TRAINING_REQUEST", "STAFF_TRAINING_REQUEST", entity.getId().toString(),
            "Training request submitted for staff " + accountId);
        return toTrainingRequestResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<StaffTrainingDtos.TrainingRequestResponse> listTrainingRequests(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return trainingRequests.findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(institutionId, accountId)
            .stream().map(this::toTrainingRequestResponse).toList();
    }

    @Transactional
    public StaffTrainingDtos.TrainingRequestResponse decideTrainingRequest(UUID requestId,
            StaffTrainingDtos.TrainingRequestDecision decision) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffTrainingRequest request = trainingRequests.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Training request not found"));
        if (request.getAccountId().equals(actorId)) {
            throw new IllegalArgumentException("A training request cannot be approved by its requester");
        }
        request.decide(decision.status(), actorId);
        audit.record(actorId, decision.status().name() + "_TRAINING_REQUEST", "STAFF_TRAINING_REQUEST",
            requestId.toString(), "Training request " + decision.status().name().toLowerCase());
        return toTrainingRequestResponse(request);
    }

    @Transactional
    public StaffTrainingDtos.TrainingRecordResponse createTrainingRecord(UUID accountId,
            StaffTrainingDtos.TrainingRecordCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        StaffTrainingRecord entity = new StaffTrainingRecord(accountId, null,
            request.completedAt(), request.outcome() != null ? request.outcome().trim() : null,
            request.certificateReference() != null ? request.certificateReference().trim() : null);
        entity.assignInstitutionId(institutionId);
        trainingRecords.save(entity);
        audit.record(actorId, "CREATE_TRAINING_RECORD", "STAFF_TRAINING_RECORD", entity.getId().toString(),
            "Training record added for staff " + accountId);
        return toTrainingRecordResponse(entity);
    }

    @Transactional
    public StaffTrainingDtos.TrainingRecordResponse createTrainingRecordFromRequest(UUID requestId,
            StaffTrainingDtos.TrainingRecordCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffTrainingRequest trainingRequest = trainingRequests.findByIdAndInstitutionId(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Training request not found"));
        if (trainingRequest.getStatus() != TrainingRequestStatus.APPROVED) {
            throw new IllegalArgumentException("Training record can only be created for approved requests");
        }
        profiles.findByAccountIdAndInstitutionId(trainingRequest.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        StaffTrainingRecord entity = new StaffTrainingRecord(trainingRequest.getAccountId(), requestId,
            request.completedAt(), request.outcome() != null ? request.outcome().trim() : null,
            request.certificateReference() != null ? request.certificateReference().trim() : null);
        entity.assignInstitutionId(institutionId);
        trainingRecords.save(entity);
        audit.record(actorId, "CREATE_TRAINING_RECORD", "STAFF_TRAINING_RECORD", entity.getId().toString(),
            "Training record created from request " + requestId);
        return toTrainingRecordResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<StaffTrainingDtos.TrainingRecordResponse> listTrainingRecords(UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return trainingRecords.findAllByInstitutionIdAndAccountIdOrderByCreatedAtDesc(institutionId, accountId)
            .stream().map(this::toTrainingRecordResponse).toList();
    }

    private StaffTrainingDtos.TrainingRequestResponse toTrainingRequestResponse(StaffTrainingRequest r) {
        return new StaffTrainingDtos.TrainingRequestResponse(r.getId(), r.getAccountId(), r.getTrainingTitle(),
            r.getProvider(), r.getStartDate(), r.getEndDate(), r.getCost(), r.getCurrency(),
            r.getStatus(), r.getApprovedBy(), r.getCreatedAt());
    }

    private StaffTrainingDtos.TrainingRecordResponse toTrainingRecordResponse(StaffTrainingRecord r) {
        return new StaffTrainingDtos.TrainingRecordResponse(r.getId(), r.getAccountId(), r.getTrainingRequestId(),
            r.getCompletedAt(), r.getOutcome(), r.getCertificateReference(), r.getCreatedAt());
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            if (!TenantContext.requireInstitutionId().equals(user.getInstitutionId())) {
                throw new IllegalStateException("Authenticated user does not belong to the current institution");
            }
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
