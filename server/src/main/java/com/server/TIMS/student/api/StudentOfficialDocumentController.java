package com.server.TIMS.student.api;

import com.server.TIMS.documents.api.DocumentRequestDtos;
import com.server.TIMS.documents.application.DocumentRequestService;
import com.server.TIMS.student.application.StudentOfficialDocumentService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/students/me")
public class StudentOfficialDocumentController {
    private final DocumentRequestService requests;
    private final StudentOfficialDocumentService documents;

    public StudentOfficialDocumentController(DocumentRequestService requests,
                                             StudentOfficialDocumentService documents) {
        this.requests = requests;
        this.documents = documents;
    }

    @GetMapping("/document-templates")
    @PreAuthorize("hasAuthority('documents:self:request')")
    public List<DocumentRequestDtos.TemplateOption> availableTemplates() {
        return requests.availableTemplates();
    }

    @GetMapping("/document-requests")
    @PreAuthorize("hasAuthority('documents:self:request')")
    public Page<DocumentRequestDtos.Response> myRequests(Pageable pageable) {
        return requests.myRequests(pageable);
    }

    @PostMapping("/document-requests")
    @PreAuthorize("hasAuthority('documents:self:request')")
    public ResponseEntity<DocumentRequestDtos.Response> request(
        @Valid @RequestBody DocumentRequestDtos.CreateRequest request) {
        return ResponseEntity.status(201).body(requests.create(request));
    }

    @GetMapping("/issued-documents/{id}/file")
    @PreAuthorize("hasAuthority('documents:self:request')")
    public ResponseEntity<Resource> issuedFile(@PathVariable UUID id) throws IOException {
        java.nio.file.Path path = documents.issuedFile(id);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .contentType(MediaType.APPLICATION_PDF)
            .contentLength(Files.size(path))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(path.getFileName().toString()).build().toString())
            .body(new FileSystemResource(path));
    }
}
