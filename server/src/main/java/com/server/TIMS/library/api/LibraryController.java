package com.server.TIMS.library.api;

import com.server.TIMS.library.application.LibraryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/library")
public class LibraryController {
    private final LibraryService service;

    public LibraryController(LibraryService service) { this.service = service; }

    @GetMapping("/catalogue")
    @PreAuthorize("hasAuthority('library:read')")
    public Page<LibraryDtos.CatalogueResponse> catalogue(
        @org.springframework.web.bind.annotation.RequestParam(required = false) String query, Pageable pageable) {
        return service.searchCatalogue(query, pageable);
    }

    @PostMapping("/catalogue")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.CatalogueResponse createCatalogue(@Valid @RequestBody LibraryDtos.CatalogueRequest request) {
        return service.createCatalogueItem(request);
    }

    @GetMapping("/catalogue/{id}/copies")
    @PreAuthorize("hasAuthority('library:read')")
    public Page<LibraryDtos.CopyResponse> copies(@PathVariable UUID id, Pageable pageable) {
        return service.copies(id, pageable);
    }

    @PostMapping("/catalogue/{id}/copies")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.CopyResponse addCopy(@PathVariable UUID id, @Valid @RequestBody LibraryDtos.CopyRequest request) {
        return service.addCopy(id, request);
    }

    @PostMapping("/copies/duplicate-check")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.BarcodeDuplicateCheckResponse checkDuplicateBarcodes(
        @Valid @RequestBody LibraryDtos.BarcodeDuplicateCheckRequest request) {
        return service.existingBarcodes(request);
    }

    @PatchMapping("/copies/{id}/status")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.CopyResponse changeCopyStatus(@PathVariable UUID id,
                                                     @Valid @RequestBody LibraryDtos.CopyStatusRequest request) {
        return service.changeCopyStatus(id, request);
    }

    @GetMapping("/loans")
    @PreAuthorize("hasAuthority('library:read')")
    public Page<LibraryDtos.LoanResponse> loans(Pageable pageable,
                                                @org.springframework.web.bind.annotation.RequestParam(defaultValue = "false") boolean overdue) {
        return service.activeLoans(pageable, overdue);
    }

    @PostMapping("/loans")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.LoanResponse checkout(@Valid @RequestBody LibraryDtos.CheckoutRequest request) {
        return service.checkout(request);
    }

    @PostMapping("/loans/{id}/return")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.LoanResponse returnLoan(@PathVariable UUID id) { return service.returnLoan(id); }

    @PostMapping("/loans/{id}/renew")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.LoanResponse renew(@PathVariable UUID id) { return service.renew(id); }

    @GetMapping("/clearances")
    @PreAuthorize("hasAuthority('library:read')")
    public Page<LibraryDtos.ClearanceResponse> clearances(Pageable pageable) { return service.clearances(pageable); }

    @PostMapping("/clearances")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.ClearanceResponse checkClearance(@Valid @RequestBody LibraryDtos.ClearanceRequest request) {
        return service.checkClearance(request);
    }

    @PostMapping("/reservations")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.ReservationResponse reserve(@Valid @RequestBody LibraryDtos.ReservationRequest request) {
        return service.reserve(request);
    }

    @GetMapping("/reservations")
    @PreAuthorize("hasAuthority('library:read')")
    public org.springframework.data.domain.Page<LibraryDtos.ReservationResponse> reservations(
        @org.springframework.web.bind.annotation.RequestParam(required = false)
        com.server.TIMS.library.domain.LibraryReservationStatus status,
        Pageable pageable) {
        return service.reservations(status, pageable);
    }

    @PostMapping("/reservations/{id}/cancel")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.ReservationResponse cancelReservation(@PathVariable UUID id) {
        return service.cancelReservation(id);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('library:read')")
    public LibraryDtos.Summary summary() { return service.summary(); }

    @GetMapping("/policy")
    @PreAuthorize("hasAuthority('library:read')")
    public LibraryDtos.LibraryPolicyResponse policy() { return service.libraryPolicy(); }

    @PutMapping("/policy")
    @PreAuthorize("hasAuthority('library:write')")
    public LibraryDtos.LibraryPolicyResponse updatePolicy(
        @Valid @RequestBody LibraryDtos.LibraryPolicyRequest request) {
        return service.updateLibraryPolicy(request);
    }
}
