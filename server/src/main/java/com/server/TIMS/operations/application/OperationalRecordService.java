package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.operations.api.OperationalDtos;
import com.server.TIMS.operations.domain.OperationalModule;
import com.server.TIMS.operations.domain.OperationalRecord;
import com.server.TIMS.operations.domain.OperationalStatus;
import com.server.TIMS.operations.repository.OperationalRecordRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class OperationalRecordService {
    private final OperationalRecordRepository records;
    private final AuditService auditService;

    public OperationalRecordService(OperationalRecordRepository records, AuditService auditService) {
        this.records = records;
        this.auditService = auditService;
    }

    @Transactional
    public OperationalDtos.Response create(OperationalModule module, OperationalDtos.CreateRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        if (records.existsByInstitutionIdAndModuleAndReferenceIgnoreCase(institutionId, module, request.reference())) {
            throw new IllegalArgumentException("Reference is already in use for this module");
        }
        OperationalRecord record = new OperationalRecord(module, request.reference(), request.title(), request.subject(), request.context(), request.status(), request.amount());
        record.assignInstitutionId(institutionId);
        records.save(record);
        auditService.record(null, "CREATE", module.name(), record.getId().toString(), "Operational record created");
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public Page<OperationalDtos.Response> search(OperationalModule module, String query, Pageable pageable) {
        var institutionId = TenantContext.requireInstitutionId();
        if (query == null || query.isBlank()) {
            return records.findAll((root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.and(
                criteriaBuilder.equal(root.get("institutionId"), institutionId),
                criteriaBuilder.equal(root.get("module"), module)), pageable).map(this::toResponse);
        }
        return records.search(institutionId, module, query, pageable).map(this::toResponse);
    }

    @Transactional
    public OperationalDtos.Response changeStatus(UUID id, OperationalStatus status) {
        OperationalRecord record = records.findByIdAndInstitutionId(id, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Operational record not found"));
        record.changeStatus(status);
        auditService.record(null, "STATUS_CHANGE", record.getModule().name(), id.toString(), "Operational status changed to " + status);
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<OperationalDtos.Summary> summaries() {
        var institutionId = TenantContext.requireInstitutionId();
        return Arrays.stream(OperationalModule.values()).map(module -> new OperationalDtos.Summary(
            module,
            records.countByInstitutionIdAndModule(institutionId, module),
            records.countByInstitutionIdAndModuleAndStatus(institutionId, module, OperationalStatus.NEEDS_ATTENTION),
            records.countByInstitutionIdAndModuleAndStatus(institutionId, module, OperationalStatus.APPROVED) + records.countByInstitutionIdAndModuleAndStatus(institutionId, module, OperationalStatus.PUBLISHED)
        )).toList();
    }

    private OperationalDtos.Response toResponse(OperationalRecord record) {
        return new OperationalDtos.Response(record.getId(), record.getModule(), record.getReference(), record.getTitle(), record.getSubject(), record.getContext(), record.getStatus(), record.getAmount(), record.getCreatedAt());
    }
}
