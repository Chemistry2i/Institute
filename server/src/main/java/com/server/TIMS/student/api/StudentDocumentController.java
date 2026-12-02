package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentDocumentService;
import com.server.TIMS.student.domain.StudentDocumentStatus;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/students")
public class StudentDocumentController {
    private static final Set<String> SORT_FIELDS = Set.of("name", "status", "uploadedAt");
    private final StudentDocumentService documentService;

    public StudentDocumentController(StudentDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/me/documents")
    @PreAuthorize("hasAuthority('student:self:documents')")
    public Page<StudentDocumentDtos.Response> myDocuments(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        return documentService.myDocuments(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "uploadedAt")));
    }

    @PostMapping(value = "/me/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('student:self:documents')")
    public ResponseEntity<StudentDocumentDtos.Response> uploadForCurrentStudent(
        @RequestParam String name, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(201).body(documentService.uploadForCurrentStudent(name, file));
    }

    @GetMapping("/me/documents/{documentId}/file")
    @PreAuthorize("hasAuthority('student:self:documents')")
    public ResponseEntity<Resource> myFile(@PathVariable UUID documentId) throws IOException {
        return fileResponse(documentService.myFile(documentId));
    }

    @GetMapping("/documents")
    @PreAuthorize("hasAuthority('student:read')")
    public Page<StudentDocumentDtos.Response> search(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) StudentDocumentStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size,
        @RequestParam(defaultValue = "uploadedAt,desc") String sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        String[] parts = sort.split(",", -1);
        if (parts.length != 2 || !SORT_FIELDS.contains(parts[0])
            || (!parts[1].equalsIgnoreCase("asc") && !parts[1].equalsIgnoreCase("desc"))) {
            throw new IllegalArgumentException("Sort must use name, status, or uploadedAt with asc or desc");
        }
        Sort.Direction direction = Sort.Direction.fromString(parts[1]);
        return documentService.search(query, status,
            PageRequest.of(page, size, Sort.by(direction, parts[0])));
    }

    @PostMapping("/documents")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<StudentDocumentDtos.Response> upload(
        @RequestParam String studentNumber, @RequestParam String name, @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(201).body(documentService.upload(studentNumber, name, file));
    }

    @GetMapping("/documents/{documentId}/file")
    @PreAuthorize("hasAuthority('student:read')")
    public ResponseEntity<Resource> file(@PathVariable UUID documentId) throws IOException {
        return fileResponse(documentService.file(documentId));
    }

    private ResponseEntity<Resource> fileResponse(StudentDocumentDtos.FileResponse file) throws IOException {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(Files.size(file.path()))
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new FileSystemResource(file.path()));
    }

    @PatchMapping("/documents/{documentId}/review")
    @PreAuthorize("hasAuthority('student:documents:verify')")
    public StudentDocumentDtos.Response review(@PathVariable UUID documentId,
                                               @Valid @RequestBody StudentDocumentDtos.ReviewRequest request) {
        return documentService.review(documentId, request);
    }
}
