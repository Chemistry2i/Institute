package com.server.TIMS.governance.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.documents.application.DocumentStorageService;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.domain.ApprovalAction;
import com.server.TIMS.governance.domain.ApprovalAttachment;
import com.server.TIMS.governance.domain.ApprovalInstance;
import com.server.TIMS.governance.repository.ApprovalActionRepository;
import com.server.TIMS.governance.repository.ApprovalAttachmentRepository;
import com.server.TIMS.governance.repository.ApprovalInstanceRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class ApprovalAttachmentService {
    private final ApprovalAttachmentRepository attachments;
    private final ApprovalInstanceRepository instances;
    private final ApprovalActionRepository actions;
    private final OrganisationalScopeService scopeService;
    private final DocumentStorageService documentStorage;
    private final AuditService audit;

    public ApprovalAttachmentService(
            ApprovalAttachmentRepository attachments,
            ApprovalInstanceRepository instances,
            ApprovalActionRepository actions,
            OrganisationalScopeService scopeService,
            DocumentStorageService documentStorage,
            AuditService audit) {
        this.attachments = attachments;
        this.instances = instances;
        this.actions = actions;
        this.scopeService = scopeService;
        this.documentStorage = documentStorage;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ApprovalAttachmentResponse> list(UUID instanceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = scopeService.currentScope().accountId();
        ApprovalInstance instance = findInstance(instanceId, institutionId);
        assertCanAccess(instance, actorId);
        return attachments.findAllByInstitutionIdAndInstanceIdOrderByUploadedAtAsc(institutionId, instanceId)
            .stream()
            .map(attachment -> new GovernanceDtos.ApprovalAttachmentResponse(
                attachment.getId(), attachment.getOriginalName(), attachment.getContentType(),
                attachment.getFileSize(), attachment.getUploadedBy(), attachment.getUploadedAt()))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ApprovalAttachmentResponse upload(UUID instanceId, MultipartFile file) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = scopeService.currentScope().accountId();
        ApprovalInstance instance = findInstance(instanceId, institutionId);
        assertCanAccess(instance, actorId);

        DocumentStorageService.StoredDocument stored = documentStorage.store(file);
        ApprovalAttachment attachment = new ApprovalAttachment(
            instanceId, actorId, stored.key(), stored.fileName(), stored.contentType(), stored.size(),
            stored.publicId(), stored.resourceType(), stored.format(), stored.version());
        attachment.assignInstitutionId(institutionId);
        ApprovalAttachment saved = attachments.save(attachment);

        ApprovalAction action = new ApprovalAction(
            instanceId, instance.getCurrentStepOrder(), actorId, "ATTACHMENT_ADDED",
            "Attached file: " + stored.fileName());
        action.assignInstitutionId(institutionId);
        actions.save(action);
        audit.record(actorId, "APPROVAL_ATTACHMENT_ADDED", "APPROVAL_INSTANCE",
            instanceId.toString(), "Attached file " + stored.fileName());
        return new GovernanceDtos.ApprovalAttachmentResponse(
            saved.getId(), saved.getOriginalName(), saved.getContentType(),
            saved.getFileSize(), saved.getUploadedBy(), saved.getUploadedAt());
    }

    @Transactional(readOnly = true)
    public DownloadableAttachment download(UUID instanceId, UUID attachmentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = scopeService.currentScope().accountId();
        ApprovalInstance instance = findInstance(instanceId, institutionId);
        assertCanAccess(instance, actorId);
        ApprovalAttachment attachment = attachments
            .findByIdAndInstitutionIdAndInstanceId(attachmentId, institutionId, instanceId)
            .orElseThrow(() -> new IllegalArgumentException("Approval attachment not found"));
        byte[] content = documentStorage.retrieve(
            attachment.getStorageKey(), attachment.getPublicId(), attachment.getResourceType(),
            attachment.getFormat(), attachment.getVersion());
        return new DownloadableAttachment(
            attachment.getOriginalName(), attachment.getContentType(), content);
    }

    private ApprovalInstance findInstance(UUID instanceId, UUID institutionId) {
        return instances.findByIdAndInstitutionId(instanceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Approval instance not found"));
    }

    private void assertCanAccess(ApprovalInstance instance, UUID actorId) {
        if (instance.getRequestedBy().equals(actorId)) return;
        scopeService.assertCanAccessUnit(instance.getAcademicUnitId());
    }

    public record DownloadableAttachment(String fileName, String contentType, byte[] content) {}
}
