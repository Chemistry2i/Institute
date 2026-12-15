package com.server.TIMS.library.api;

import com.server.TIMS.library.application.LibraryExtensionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;

import java.util.List;

@RestController
@RequestMapping("/library")
public class LibraryExtensionsController {
    private final LibraryExtensionsService service;

    public LibraryExtensionsController(LibraryExtensionsService service) {
        this.service = service;
    }

    @PostMapping(value = "/repository/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryExtensionsDtos.RepositoryItemResponse uploadRepositoryItem(
        @RequestPart("metadata") @Valid LibraryExtensionsDtos.RepositoryUploadRequest metadata,
        @RequestPart("file") MultipartFile file) {
        return service.uploadRepositoryItem(metadata, file);
    }

    @GetMapping("/repository/{itemId}/file")
    @PreAuthorize("hasAnyAuthority('library:read','library:write','student:self:read')")
    public ResponseEntity<ByteArrayResource> repositoryFile(@PathVariable java.util.UUID itemId) {
        var file = service.repositoryFile(itemId);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
            .header("X-Content-Type-Options", "nosniff")
            .contentType(MediaType.APPLICATION_PDF)
            .contentLength(file.content().length)
            .body(new ByteArrayResource(file.content()));
    }

    @GetMapping(value = "/copies/{copyId}/barcode-label", produces = "image/svg+xml")
    @PreAuthorize("hasAnyAuthority('library:read','library:write')")
    public String barcodeLabel(@PathVariable java.util.UUID copyId) {
        return service.barcodeLabel(copyId);
    }

    @GetMapping("/isbn/{isbn}")
    @PreAuthorize("hasAnyAuthority('library:read','library:write')")
    public LibraryExtensionsDtos.IsbnMetadataResponse lookupIsbn(
        @PathVariable @Pattern(regexp = "[0-9Xx -]{10,17}") String isbn) {
        return service.lookupIsbn(isbn);
    }

    @PostMapping("/repository")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryExtensionsDtos.RepositoryItemResponse createRepositoryItem(
        @Valid @RequestBody LibraryExtensionsDtos.RepositoryItemRequest request) {
        return service.createRepositoryItem(request);
    }

    @PatchMapping("/repository/{itemId}/publication")
    @PreAuthorize("hasAuthority('library:write')")
    public void publishRepositoryItem(@PathVariable java.util.UUID itemId,
        @Valid @RequestBody LibraryExtensionsDtos.RepositoryPublishRequest request) {
        service.setRepositoryPublished(itemId, request.published());
    }

    @GetMapping("/repository")
    @PreAuthorize("hasAnyAuthority('library:read','library:write','student:self:read')")
    public List<LibraryExtensionsDtos.RepositoryItemResponse> repositoryItems() {
        return service.repositoryItems();
    }

    @PostMapping("/repository/{itemId}/loans")
    @PreAuthorize("hasAnyAuthority('library:read','library:write','student:self:read')")
    public LibraryExtensionsDtos.DigitalLoanResponse checkoutDigitalLoan(@PathVariable java.util.UUID itemId,
        @Valid @RequestBody(required = false) LibraryExtensionsDtos.DigitalLoanCreateRequest request) {
        return service.checkoutDigitalLoan(itemId, request);
    }

    @GetMapping("/digital-loans")
    @PreAuthorize("hasAnyAuthority('library:read','library:write','student:self:read')")
    public List<LibraryExtensionsDtos.DigitalLoanResponse> digitalLoans() {
        return service.listDigitalLoans();
    }

    @PostMapping("/digital-loans/{loanId}/return")
    @PreAuthorize("hasAnyAuthority('library:write','student:self:read')")
    public LibraryExtensionsDtos.DigitalLoanResponse returnDigitalLoan(@PathVariable java.util.UUID loanId) {
        return service.returnDigitalLoan(loanId);
    }
}
