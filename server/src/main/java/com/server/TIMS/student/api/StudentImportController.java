package com.server.TIMS.student.api;

import com.server.TIMS.student.application.StudentImportService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/students/imports")
public class StudentImportController {
    private final StudentImportService importService;

    public StudentImportController(StudentImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/preview")
    @PreAuthorize("hasAuthority('student:write')")
    public ResponseEntity<StudentImportDtos.BatchResponse> preview(
        @RequestParam("file") MultipartFile file,
        @RequestParam("idempotencyKey") String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(importService.preview(file, idempotencyKey));
    }

    @PostMapping("/{batchId}/commit")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentImportDtos.BatchResponse commit(@PathVariable UUID batchId) {
        return importService.commit(batchId);
    }

    @PostMapping("/{batchId}/retry")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentImportDtos.BatchResponse retry(@PathVariable UUID batchId) {
        return importService.commit(batchId);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('student:read')")
    public List<StudentImportDtos.BatchResponse> list() {
        return importService.list();
    }

    @GetMapping("/{batchId}")
    @PreAuthorize("hasAuthority('student:read')")
    public StudentImportDtos.BatchResponse get(@PathVariable UUID batchId) {
        return importService.get(batchId);
    }

    @GetMapping(value = "/{batchId}/rows/export", produces = "text/csv")
    @PreAuthorize("hasAuthority('student:read')")
    public ResponseEntity<byte[]> exportRows(@PathVariable UUID batchId) {
        byte[] csv = importService.exportRows(batchId).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=\"student-import-" + batchId + "-rows.csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv);
    }

    @PostMapping("/{batchId}/reconcile")
    @PreAuthorize("hasAuthority('student:write')")
    public StudentImportDtos.BatchResponse reconcile(@PathVariable UUID batchId) {
        return importService.reconcile(batchId);
    }
}
