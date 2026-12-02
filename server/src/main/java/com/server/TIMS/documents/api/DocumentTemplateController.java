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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.file.Files;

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

    @PostMapping("/templates/{id}/publish")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.PublishResponse publish(@PathVariable UUID id) { return service.publish(id); }

    @GetMapping("/issued")
    @PreAuthorize("hasAuthority('documents:read')")
    public Page<DocumentDtos.IssuedDocumentResponse> issued(Pageable pageable) { return service.issued(pageable); }

    @PostMapping("/issued")
    @PreAuthorize("hasAuthority('documents:write')")
    public DocumentDtos.IssuedDocumentResponse issue(@Valid @RequestBody DocumentDtos.IssueRequest request) {
        return service.issue(request);
    }

    @GetMapping("/issued/{id}/file")
    @PreAuthorize("hasAuthority('documents:read')")
    public ResponseEntity<Resource> issuedFile(@PathVariable UUID id) throws java.io.IOException {
        java.nio.file.Path path = service.issuedFile(id);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .contentLength(Files.size(path))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(path.getFileName().toString()).build().toString())
            .body(new FileSystemResource(path));
    }
}
