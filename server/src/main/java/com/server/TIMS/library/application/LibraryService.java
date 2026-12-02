package com.server.TIMS.library.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.library.api.LibraryDtos;
import com.server.TIMS.library.domain.LibraryCatalogueItem;
import com.server.TIMS.library.domain.LibraryClearance;
import com.server.TIMS.library.domain.LibraryCopy;
import com.server.TIMS.library.domain.LibraryCopyStatus;
import com.server.TIMS.library.domain.LibraryLoan;
import com.server.TIMS.library.repository.LibraryCatalogueRepository;
import com.server.TIMS.library.repository.LibraryClearanceRepository;
import com.server.TIMS.library.repository.LibraryCopyRepository;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.library.repository.LibraryReservationRepository;
import com.server.TIMS.library.domain.LibraryReservation;
import com.server.TIMS.library.domain.LibraryReservationStatus;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class LibraryService {
    private static final long LOAN_DAYS = 14;
    private static final int MAX_RENEWALS = 1;

    private final LibraryCatalogueRepository catalogue;
    private final LibraryCopyRepository copies;
    private final LibraryLoanRepository loans;
    private final LibraryClearanceRepository clearances;
    private final StudentRepository students;
    private final AuditService auditService;
    private final LibraryReservationRepository reservations;

    public LibraryService(LibraryCatalogueRepository catalogue, LibraryCopyRepository copies,
                          LibraryLoanRepository loans, LibraryClearanceRepository clearances,
                          StudentRepository students, LibraryReservationRepository reservations,
                          AuditService auditService) {
        this.catalogue = catalogue;
        this.copies = copies;
        this.loans = loans;
        this.clearances = clearances;
        this.students = students;
        this.reservations = reservations;
        this.auditService = auditService;
    }

    @Transactional
    public LibraryDtos.CatalogueResponse createCatalogueItem(LibraryDtos.CatalogueRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCatalogueItem item = new LibraryCatalogueItem(request.title().trim(), request.author().trim(),
            clean(request.isbn()), clean(request.publisher()), clean(request.subject()), request.publicationYear());
        item.assignInstitutionId(institutionId);
        catalogue.save(item);
        auditService.record(currentActorId(), "CREATE", "LIBRARY_CATALOGUE", item.getId().toString(), "Catalogue title created");
        return toCatalogueResponse(item);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.CatalogueResponse> searchCatalogue(String query, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return catalogue.search(institutionId, query == null ? "" : query.trim(), pageable)
            .map(this::toCatalogueResponse);
    }

    @Transactional
    public LibraryDtos.CopyResponse addCopy(UUID catalogueId, LibraryDtos.CopyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(catalogueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Catalogue title not found"));
        String barcode = request.barcode().trim();
        if (copies.existsByInstitutionIdAndBarcodeIgnoreCase(institutionId, barcode)) {
            throw new IllegalArgumentException("Barcode is already in use");
        }
        LibraryCopy copy = new LibraryCopy(item.getId(), barcode, request.location().trim());
        copy.assignInstitutionId(institutionId);
        copies.save(copy);
        auditService.record(currentActorId(), "CREATE", "LIBRARY_COPY", copy.getId().toString(), "Library copy created");
        return toCopyResponse(copy);
    }

    @Transactional
    public LibraryDtos.CopyResponse changeCopyStatus(UUID copyId, LibraryDtos.CopyStatusRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCopy copy = copies.findByIdAndInstitutionId(copyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Library copy not found"));
        if (copy.getStatus() == LibraryCopyStatus.ON_LOAN || request.status() == LibraryCopyStatus.ON_LOAN) {
            throw new IllegalArgumentException("On-loan status is managed by checkout and return actions");
        }
        copy.changeStatus(request.status());
        auditService.record(currentActorId(), "STATUS_CHANGE", "LIBRARY_COPY", copyId.toString(),
            "Copy status changed to " + request.status());
        return toCopyResponse(copy);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.CopyResponse> copies(UUID catalogueId, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        catalogue.findByIdAndInstitutionId(catalogueId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Catalogue title not found"));
        return copies.findAllByInstitutionIdAndCatalogueItemId(institutionId, catalogueId, pageable)
            .map(this::toCopyResponse);
    }

    @Transactional
    public LibraryDtos.LoanResponse checkout(LibraryDtos.CheckoutRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        LibraryCopy copy = copies.lockByBarcodeAndInstitutionId(request.barcode().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Library copy not found"));
        if (copy.getStatus() != LibraryCopyStatus.AVAILABLE) {
            throw new IllegalArgumentException("This copy is not available for checkout");
        }
        LibraryReservation held = reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.READY).stream()
            .filter(reservation -> reservation.getStudentId().equals(student.getId())
                && reservation.getCopyId() != null
                && reservation.getCopyId().equals(copy.getId()))
            .findFirst().orElse(null);
        if (held == null) {
            boolean titleReserved = !reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                    institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.PENDING).isEmpty();
            if (titleReserved) {
                throw new IllegalArgumentException("This copy is reserved; it can only be checked out through the reservation queue");
            }
        }
        LibraryLoan loan = new LibraryLoan(copy.getId(), student.getId(), LocalDate.now().plusDays(LOAN_DAYS));
        loan.assignInstitutionId(institutionId);
        copy.changeStatus(LibraryCopyStatus.ON_LOAN);
        loans.save(loan);
        if (held != null) held.fulfill();
        auditService.record(currentActorId(), "CHECKOUT", "LIBRARY_LOAN", loan.getId().toString(),
            "Copy " + copy.getBarcode() + " checked out to " + student.getStudentNumber());
        return toLoanResponse(loan);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.LoanResponse> activeLoans(Pageable pageable, boolean overdueOnly) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Page<LibraryLoan> result = overdueOnly
            ? loans.findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, LocalDate.now(), pageable)
            : loans.findAllByInstitutionIdAndReturnedAtIsNull(institutionId, pageable);
        return result.map(this::toLoanResponse);
    }

    @Transactional
    public LibraryDtos.LoanResponse returnLoan(UUID loanId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryLoan loan = loans.findByIdAndInstitutionId(loanId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
        if (loan.getReturnedAt() != null) throw new IllegalArgumentException("Loan has already been returned");
        LibraryCopy copy = copies.findByIdAndInstitutionId(loan.getCopyId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan copy is missing"));
        loan.markReturned();
        copy.changeStatus(LibraryCopyStatus.AVAILABLE);
        reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.PENDING).stream()
            .findFirst().ifPresent(reservation -> reservation.markReady(copy.getId()));
        auditService.record(currentActorId(), "RETURN", "LIBRARY_LOAN", loanId.toString(), "Library copy returned");
        return toLoanResponse(loan);
    }

    @Transactional
    public LibraryDtos.LoanResponse renew(UUID loanId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryLoan loan = loans.findByIdAndInstitutionId(loanId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
        if (loan.getReturnedAt() != null) throw new IllegalArgumentException("Returned loans cannot be renewed");
        if (loan.getRenewalCount() >= MAX_RENEWALS) throw new IllegalArgumentException("This loan has reached its renewal limit");
        loan.renew(loan.getDueOn().isBefore(LocalDate.now()) ? LocalDate.now().plusDays(LOAN_DAYS) : loan.getDueOn().plusDays(LOAN_DAYS));
        auditService.record(currentActorId(), "RENEW", "LIBRARY_LOAN", loanId.toString(), "Loan renewed");
        return toLoanResponse(loan);
    }

    @Transactional
    public LibraryDtos.ClearanceResponse checkClearance(LibraryDtos.ClearanceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        var outstanding = loans.findAllByInstitutionIdAndStudentIdAndReturnedAtIsNull(institutionId, student.getId());
        String status = outstanding.isEmpty() ? "CLEARED" : "BLOCKED";
        String reason = outstanding.isEmpty() ? "No library loans are outstanding"
            : outstanding.size() + " library loan(s) must be returned before clearance";
        LibraryClearance clearance = new LibraryClearance(student.getId(), status, reason);
        clearance.assignInstitutionId(institutionId);
        clearances.save(clearance);
        auditService.record(currentActorId(), "CHECK", "LIBRARY_CLEARANCE", clearance.getId().toString(),
            "Clearance " + status + " for " + student.getStudentNumber());
        return toClearanceResponse(clearance, student);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.ClearanceResponse> clearances(Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return clearances.findAllByInstitutionIdOrderByCheckedAtDesc(institutionId, pageable).map(clearance -> {
            Student student = students.findByIdAndInstitutionId(clearance.getStudentId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Clearance student is missing"));
            return toClearanceResponse(clearance, student);
        });
    }

    @Transactional(readOnly = true)
    public LibraryDtos.Summary summary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return new LibraryDtos.Summary(
            catalogue.countByInstitutionId(institutionId), copies.countByInstitutionIdAndStatus(institutionId, LibraryCopyStatus.AVAILABLE),
            loans.countByInstitutionIdAndReturnedAtIsNull(institutionId),
            loans.countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, LocalDate.now()));
    }

    @Transactional
    public LibraryDtos.ReservationResponse reserve(LibraryDtos.ReservationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(request.catalogueItemId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Catalogue title not found"));
        if (reservations.existsByInstitutionIdAndCatalogueItemIdAndStudentIdAndStatusIn(
            institutionId, item.getId(), student.getId(),
            List.of(LibraryReservationStatus.PENDING, LibraryReservationStatus.READY))) {
            throw new IllegalArgumentException("Student already has an active reservation for this title");
        }
        LibraryReservation reservation = new LibraryReservation(item.getId(), student.getId(),
            Instant.now().plusSeconds(604800));
        reservation.assignInstitutionId(institutionId);
        reservations.save(reservation);
        auditService.record(currentActorId(), "RESERVE", "LIBRARY_RESERVATION",
            reservation.getId().toString(), "Reservation requested for " + item.getTitle());
        return toReservationResponse(reservation);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.ReservationResponse> reservations(Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return reservations.findAllByInstitutionIdOrderByRequestedAtDesc(institutionId, pageable)
            .map(this::toReservationResponse);
    }

    @Transactional
    public LibraryDtos.ReservationResponse cancelReservation(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryReservation reservation = reservations.findByIdAndInstitutionIdForUpdate(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Library reservation not found"));
        if (reservation.getStatus() == LibraryReservationStatus.FULFILLED
            || reservation.getStatus() == LibraryReservationStatus.CANCELLED
            || reservation.getStatus() == LibraryReservationStatus.EXPIRED) {
            throw new IllegalArgumentException("Reservation cannot be cancelled in its current state");
        }
        reservation.cancel();
        auditService.record(currentActorId(), "CANCEL", "LIBRARY_RESERVATION", id.toString(),
            "Library reservation cancelled");
        return toReservationResponse(reservation);
    }

    private LibraryDtos.CatalogueResponse toCatalogueResponse(LibraryCatalogueItem item) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return new LibraryDtos.CatalogueResponse(item.getId(), item.getTitle(), item.getAuthor(), item.getIsbn(),
            item.getPublisher(), item.getSubject(), item.getPublicationYear(),
            copies.countByInstitutionIdAndCatalogueItemIdAndStatus(institutionId, item.getId(), LibraryCopyStatus.AVAILABLE));
    }

    private LibraryDtos.ReservationResponse toReservationResponse(LibraryReservation reservation) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(reservation.getCatalogueItemId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Reservation catalogue title is missing"));
        Student student = students.findByIdAndInstitutionId(reservation.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Reservation student is missing"));
        String copyBarcode = null;
        if (reservation.getCopyId() != null) {
            copyBarcode = copies.findByIdAndInstitutionId(reservation.getCopyId(), institutionId)
                .map(LibraryCopy::getBarcode).orElse(null);
        }
        return new LibraryDtos.ReservationResponse(reservation.getId(), item.getId(), item.getTitle(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            reservation.getCopyId(), copyBarcode, reservation.getStatus(), reservation.getRequestedAt(),
            reservation.getExpiresAt(), reservation.getReadyAt());
    }

    private LibraryDtos.CopyResponse toCopyResponse(LibraryCopy copy) {
        return new LibraryDtos.CopyResponse(copy.getId(), copy.getCatalogueItemId(), copy.getBarcode(), copy.getLocation(), copy.getStatus());
    }

    private LibraryDtos.LoanResponse toLoanResponse(LibraryLoan loan) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCopy copy = copies.findByIdAndInstitutionId(loan.getCopyId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan copy is missing"));
        LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(copy.getCatalogueItemId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Catalogue title is missing"));
        Student student = students.findByIdAndInstitutionId(loan.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan student is missing"));
        long overdue = loan.getReturnedAt() == null && loan.getDueOn().isBefore(LocalDate.now())
            ? ChronoUnit.DAYS.between(loan.getDueOn(), LocalDate.now()) : 0;
        return new LibraryDtos.LoanResponse(loan.getId(), copy.getBarcode(), item.getTitle(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), loan.getIssuedAt(), loan.getDueOn(),
            loan.getRenewalCount(), overdue);
    }

    private LibraryDtos.ClearanceResponse toClearanceResponse(LibraryClearance clearance, Student student) {
        return new LibraryDtos.ClearanceResponse(clearance.getId(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), clearance.getStatus(), clearance.getReason(), clearance.getCheckedAt());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID currentActorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof com.server.TIMS.security.TenantUserDetails user
            ? user.getUserId() : null;
    }
}
