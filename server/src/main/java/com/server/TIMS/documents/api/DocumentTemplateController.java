package com.server.TIMS.documents.api;

import com.server.TIMS.documents.application.DocumentTemplateService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/documents")
public class DocumentTemplateController {
    private final DocumentTemplateService service;

    public DocumentTemplateController(DocumentTemplateService service) { this.service = service; }

    @GetMapping("/templates")
    @PreAuthorize("hasAuthority('documents:read')")
    public Page<DocumentDtos.TemplateResponse> templates(Pageable pageable) { return service.templates(pageable); }

    @PostMapping("/templates")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.TemplateResponse create(@Valid @RequestBody DocumentDtos.TemplateRequest request) {
        return service.create(request);
    }

    @PutMapping("/templates/{id}")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.TemplateResponse update(@PathVariable UUID id,
                                                @Valid @RequestBody DocumentDtos.TemplateRequest request) {
        return service.updateDraft(id, request);
    }

    @PostMapping("/branding-assets")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.BrandingAssetResponse uploadBrandingAsset(@RequestPart("file") MultipartFile file) {
        return service.uploadBrandingAsset(file);
    }

    @GetMapping("/branding-assets/{id}/file")
    @PreAuthorize("hasAuthority('documents:read')")
    public ResponseEntity<Resource> brandingAssetFile(@PathVariable UUID id) {
        var file = service.brandingAssetFile(id);
        return ResponseEntity.ok()
            .cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }

    @PostMapping("/templates/{id}/submit")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.PublishResponse submit(@PathVariable UUID id) { return service.submitForApproval(id); }

    @PostMapping("/templates/{id}/approve")
    @PreAuthorize("hasAuthority('documents:approve')")
    public DocumentDtos.PublishResponse approve(@PathVariable UUID id,
                                                @Valid @RequestBody DocumentDtos.ReviewRequest request) {
        return service.approve(id, request.note());
    }

    @PostMapping("/templates/{id}/request-changes")
    @PreAuthorize("hasAuthority('documents:approve')")
    public DocumentDtos.PublishResponse requestChanges(@PathVariable UUID id,
                                                       @Valid @RequestBody DocumentDtos.ReviewRequest request) {
        return service.requestChanges(id, request.note());
    }

    @GetMapping("/issued")
    @PreAuthorize("hasAuthority('documents:read')")
    public Page<DocumentDtos.IssuedDocumentResponse> issued(Pageable pageable) { return service.issued(pageable); }

    @PostMapping("/issued")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.IssuedDocumentResponse issue(@Valid @RequestBody DocumentDtos.IssueRequest request) {
        return service.issue(request);
    }

    @GetMapping("/issued/{id}/verify")
    @PreAuthorize("hasAuthority('documents:read')")
    public DocumentDtos.VerificationResponse verify(@PathVariable UUID id) {
        return service.verify(id);
    }

    @PostMapping("/issued/{id}/revoke")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.IssuedDocumentResponse revoke(@PathVariable UUID id,
                                                      @Valid @RequestBody DocumentDtos.RevokeRequest request) {
        return service.revoke(id, request.reason());
    }

    @PostMapping("/issued/{id}/reissue")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.IssuedDocumentResponse reissue(@PathVariable UUID id,
                                                       @Valid @RequestBody DocumentDtos.ReissueRequest request) {
        return service.reissue(id, request);
    }

    @GetMapping("/issued/{id}/file")
    @PreAuthorize("hasAuthority('documents:read')")
    public ResponseEntity<Resource> issuedFile(@PathVariable UUID id) {
        var file = service.issuedFile(id);
        return ResponseEntity.ok()
            .cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.APPLICATION_PDF)
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }
}
