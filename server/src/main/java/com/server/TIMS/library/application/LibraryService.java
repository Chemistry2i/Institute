package com.server.TIMS.library.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.library.api.LibraryDtos;
import com.server.TIMS.library.domain.LibraryAutomationEvent;
import com.server.TIMS.library.domain.LibraryCatalogueItem;
import com.server.TIMS.library.domain.LibraryClearance;
import com.server.TIMS.library.domain.LibraryCopy;
import com.server.TIMS.library.domain.LibraryCopyStatus;
import com.server.TIMS.library.domain.LibraryFineCharge;
import com.server.TIMS.library.domain.LibraryLoan;
import com.server.TIMS.library.domain.LibraryPolicy;
import com.server.TIMS.library.repository.LibraryCatalogueRepository;
import com.server.TIMS.library.repository.LibraryClearanceRepository;
import com.server.TIMS.library.repository.LibraryCopyRepository;
import com.server.TIMS.library.repository.LibraryLoanRepository;
import com.server.TIMS.library.repository.LibraryFineChargeRepository;
import com.server.TIMS.library.repository.LibraryAutomationEventRepository;
import com.server.TIMS.library.repository.LibraryPolicyRepository;
import com.server.TIMS.library.repository.LibraryReservationRepository;
import com.server.TIMS.library.domain.LibraryReservation;
import com.server.TIMS.library.domain.LibraryReservationStatus;
import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.Instant;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class LibraryService {
    private final LibraryCatalogueRepository catalogue;
    private final LibraryCopyRepository copies;
    private final LibraryLoanRepository loans;
    private final LibraryClearanceRepository clearances;
    private final StudentRepository students;
    private final AuditService auditService;
    private final LibraryReservationRepository reservations;
    private final LibraryPolicyRepository policies;
    private final LibraryFineChargeRepository fineCharges;
    private final LibraryAutomationEventRepository automationEvents;
    private final InstitutionRepository institutions;
    private final FinanceService finance;
    private final NotificationService notifications;

    public LibraryService(LibraryCatalogueRepository catalogue, LibraryCopyRepository copies,
                          LibraryLoanRepository loans, LibraryClearanceRepository clearances,
                          StudentRepository students, LibraryReservationRepository reservations,
                          LibraryPolicyRepository policies, LibraryFineChargeRepository fineCharges,
                          LibraryAutomationEventRepository automationEvents, InstitutionRepository institutions,
                          FinanceService finance, NotificationService notifications, AuditService auditService) {
        this.catalogue = catalogue;
        this.copies = copies;
        this.loans = loans;
        this.clearances = clearances;
        this.students = students;
        this.reservations = reservations;
        this.policies = policies;
        this.fineCharges = fineCharges;
        this.automationEvents = automationEvents;
        this.institutions = institutions;
        this.finance = finance;
        this.notifications = notifications;
        this.auditService = auditService;
    }

    @Transactional
    public LibraryDtos.CatalogueResponse createCatalogueItem(LibraryDtos.CatalogueRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LibraryCatalogueItem item = new LibraryCatalogueItem(request.title().trim(), request.author().trim(),
            clean(request.isbn()), clean(request.publisher()), clean(request.edition()),
            clean(request.subject()), request.publicationYear());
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

    @Transactional(readOnly = true)
    public LibraryDtos.BarcodeDuplicateCheckResponse existingBarcodes(
        LibraryDtos.BarcodeDuplicateCheckRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<String> normalized = request.barcodes().stream()
            .map(barcode -> barcode.trim().toLowerCase(java.util.Locale.ROOT))
            .distinct().toList();
        return new LibraryDtos.BarcodeDuplicateCheckResponse(
            copies.findExistingBarcodes(institutionId, normalized));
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
        if (request.status() == LibraryCopyStatus.AVAILABLE) {
            promoteNextReservation(institutionId, copy, policyFor(institutionId), Instant.now());
        }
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
        Institution institution = requireInstitution(institutionId);
        LibraryPolicy policy = policyFor(institutionId);
        LocalDate today = LocalDate.now(ZoneId.of(institution.getTimezone()));
        Student student = students.findByStudentNumberIgnoreCaseAndInstitutionId(request.studentNumber().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        LibraryCopy copy = copies.lockByBarcodeAndInstitutionId(request.barcode().trim(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Library copy not found"));
        if (copy.getStatus() != LibraryCopyStatus.AVAILABLE) {
            throw new IllegalArgumentException("This copy is not available for checkout");
        }
        List<LibraryReservation> readyHolds = reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
            institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.READY);
        LibraryReservation held = readyHolds.stream()
            .filter(reservation -> reservation.getStudentId().equals(student.getId())
                && reservation.getCopyId() != null
                && reservation.getCopyId().equals(copy.getId()))
            .findFirst().orElse(null);
        if (held != null && !held.getExpiresAt().isAfter(Instant.now())) held = null;
        if (held == null) {
            boolean copyHeld = readyHolds.stream().anyMatch(reservation ->
                copy.getId().equals(reservation.getCopyId()) && reservation.getExpiresAt().isAfter(Instant.now()));
            boolean titleReserved = !reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                    institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.PENDING).isEmpty();
            if (copyHeld || titleReserved) {
                throw new IllegalArgumentException("This copy is reserved; it can only be checked out through the reservation queue");
            }
        }
        LibraryLoan loan = new LibraryLoan(copy.getId(), student.getId(), today.plusDays(policy.getLoanDays()));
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
        LocalDate today = localToday(institutionId);
        Page<LibraryLoan> result = overdueOnly
            ? loans.findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, today, pageable)
            : loans.findAllByInstitutionIdAndReturnedAtIsNull(institutionId, pageable);
        return result.map(this::toLoanResponse);
    }

    @Transactional
    public LibraryDtos.LoanResponse returnLoan(UUID loanId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = requireInstitution(institutionId);
        LibraryLoan loan = loans.findByIdAndInstitutionIdForUpdate(loanId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
        if (loan.getReturnedAt() != null) throw new IllegalArgumentException("Loan has already been returned");
        LibraryCopy copy = copies.findByIdAndInstitutionIdForUpdate(loan.getCopyId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan copy is missing"));
        LibraryPolicy policy = policyFor(institutionId);
        LocalDate today = LocalDate.now(ZoneId.of(institution.getTimezone()));
        assessFines(institutionId, institution, policy, loan, today);
        loan.markReturned();
        copy.changeStatus(LibraryCopyStatus.AVAILABLE);
        promoteNextReservation(institutionId, copy, policy, Instant.now());
        auditService.record(currentActorId(), "RETURN", "LIBRARY_LOAN", loanId.toString(), "Library copy returned");
        return toLoanResponse(loan);
    }

    @Transactional
    public LibraryDtos.LoanResponse renew(UUID loanId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = requireInstitution(institutionId);
        LibraryLoan loan = loans.findByIdAndInstitutionIdForUpdate(loanId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Loan not found"));
        LibraryPolicy policy = policyFor(institutionId);
        LocalDate today = LocalDate.now(ZoneId.of(institution.getTimezone()));
        if (loan.getReturnedAt() != null) throw new IllegalArgumentException("Returned loans cannot be renewed");
        if (loan.getDueOn().isBefore(today)) throw new IllegalArgumentException("Overdue loans cannot be renewed");
        if (loan.getRenewalCount() >= policy.getMaxRenewals()) {
            throw new IllegalArgumentException("This loan has reached its renewal limit");
        }
        LibraryCopy copy = copies.findByIdAndInstitutionId(loan.getCopyId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan copy is missing"));
        boolean anotherHoldWaiting = List.of(LibraryReservationStatus.PENDING, LibraryReservationStatus.READY).stream()
            .flatMap(status -> reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                institutionId, copy.getCatalogueItemId(), status).stream())
            .anyMatch(reservation -> !reservation.getStudentId().equals(loan.getStudentId()));
        if (anotherHoldWaiting) throw new IllegalArgumentException("This title has another student waiting in the reservation queue");
        loan.renew(loan.getDueOn().plusDays(policy.getLoanDays()));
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
            loans.countByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(institutionId, localToday(institutionId)));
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
        LibraryPolicy policy = policyFor(institutionId);
        LibraryReservation reservation = new LibraryReservation(item.getId(), student.getId(),
            Instant.now().plus(policy.getReservationExpiryDays(), ChronoUnit.DAYS));
        reservation.assignInstitutionId(institutionId);
        reservations.save(reservation);
        copies.findAllByInstitutionIdAndCatalogueItemIdAndStatus(institutionId, item.getId(),
                LibraryCopyStatus.AVAILABLE, PageRequest.of(0, 1, Sort.by("barcode").ascending()))
            .stream().findFirst()
            .flatMap(available -> copies.findByIdAndInstitutionIdForUpdate(available.getId(), institutionId))
            .ifPresent(copy -> promoteNextReservation(institutionId, copy, policy, Instant.now()));
        auditService.record(currentActorId(), "RESERVE", "LIBRARY_RESERVATION",
            reservation.getId().toString(), "Reservation requested for " + item.getTitle());
        return toReservationResponse(reservation);
    }

    @Transactional(readOnly = true)
    public Page<LibraryDtos.ReservationResponse> reservations(LibraryReservationStatus status, Pageable pageable) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Page<LibraryReservation> page = status == null
            ? reservations.findAllByInstitutionIdOrderByRequestedAtDesc(institutionId, pageable)
            : reservations.findAllByInstitutionIdAndStatusOrderByRequestedAtDesc(institutionId, status, pageable);
        return page.map(this::toReservationResponse);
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
        UUID copyId = reservation.getCopyId();
        reservation.cancel();
        if (copyId != null) {
            LibraryCopy copy = copies.findByIdAndInstitutionIdForUpdate(copyId, institutionId)
                .orElseThrow(() -> new IllegalStateException("Reservation copy is missing"));
            if (copy.getStatus() == LibraryCopyStatus.AVAILABLE) {
                promoteNextReservation(institutionId, copy, policyFor(institutionId), Instant.now());
            }
        }
        auditService.record(currentActorId(), "CANCEL", "LIBRARY_RESERVATION", id.toString(),
            "Library reservation cancelled");
        return toReservationResponse(reservation);
    }

    @Transactional(readOnly = true)
    public LibraryDtos.LibraryPolicyResponse libraryPolicy() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return policyResponse(policyFor(institutionId), requireInstitution(institutionId));
    }

    @Transactional
    public LibraryDtos.LibraryPolicyResponse updateLibraryPolicy(LibraryDtos.LibraryPolicyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Institution institution = requireInstitution(institutionId);
        if (!(request.firstOverdueNoticeDays() < request.secondOverdueNoticeDays()
            && request.secondOverdueNoticeDays() < request.finalOverdueNoticeDays())) {
            throw new IllegalArgumentException("Overdue notice thresholds must increase from first to final notice");
        }
        LibraryPolicy policy = policies.findByInstitutionId(institutionId).orElseGet(() -> {
            LibraryPolicy created = new LibraryPolicy();
            created.assignInstitutionId(institutionId);
            return created;
        });
        policy.update(request.loanDays(), request.maxRenewals(), request.holdPickupHours(),
            request.reservationExpiryDays(), request.dueReminderDays(), request.firstOverdueNoticeDays(),
            request.secondOverdueNoticeDays(), request.finalOverdueNoticeDays(), request.fineGraceDays(),
            request.finePerDay().setScale(4, RoundingMode.HALF_UP),
            request.fineCap() == null ? null : request.fineCap().setScale(4, RoundingMode.HALF_UP),
            institution.getCurrency());
        policies.save(policy);
        auditService.record(currentActorId(), "UPDATE", "LIBRARY_POLICY", policy.getId().toString(),
            "Library circulation and fine policy updated");
        return policyResponse(policy, institution);
    }

    @Transactional
    public void processAutomation() {
        Instant now = Instant.now();
        for (Institution institution : institutions.findAll()) {
            if (!institution.isActive()) continue;
            UUID institutionId = institution.getId();
            LibraryPolicy policy = policyFor(institutionId);
            LocalDate today = LocalDate.now(ZoneId.of(institution.getTimezone()));
            expireReservations(institutionId, policy, now);
            processReadyReservationNotices(institutionId, policy, now);
            for (LibraryLoan loan : loans.findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBefore(
                institutionId, today)) {
                processLoanAutomation(institution, policy, loan, today);
            }
            LocalDate lastReminderDate = today.plusDays(policy.getDueReminderDays());
            for (LibraryLoan loan : loans.findAllByInstitutionIdAndReturnedAtIsNullAndDueOnBetween(
                institutionId, today, lastReminderDate)) {
                processLoanAutomation(institution, policy, loan, today);
            }
        }
    }

    private void expireReservations(UUID institutionId, LibraryPolicy policy, Instant now) {
        for (LibraryReservation candidate : reservations.findAllByInstitutionIdAndStatusAndExpiresAtLessThanEqual(
            institutionId, LibraryReservationStatus.PENDING, now)) {
            reservations.findByIdAndInstitutionIdForUpdate(candidate.getId(), institutionId)
                .filter(row -> row.getStatus() == LibraryReservationStatus.PENDING
                    && !row.getExpiresAt().isAfter(now))
                .ifPresent(LibraryReservation::expire);
        }
        for (LibraryReservation candidate : reservations.findAllByInstitutionIdAndStatusAndExpiresAtLessThanEqual(
            institutionId, LibraryReservationStatus.READY, now)) {
            LibraryReservation reservation = reservations.findByIdAndInstitutionIdForUpdate(
                    candidate.getId(), institutionId)
                .filter(row -> row.getStatus() == LibraryReservationStatus.READY
                    && !row.getExpiresAt().isAfter(now))
                .orElse(null);
            if (reservation == null) continue;
            UUID copyId = reservation.getCopyId();
            reservation.expire();
            if (copyId == null) continue;
            LibraryCopy copy = copies.findByIdAndInstitutionIdForUpdate(copyId, institutionId)
                .orElseThrow(() -> new IllegalStateException("Expired reservation copy is missing"));
            if (copy.getStatus() == LibraryCopyStatus.AVAILABLE) {
                promoteNextReservation(institutionId, copy, policy, now);
            }
        }
    }

    private void processReadyReservationNotices(UUID institutionId, LibraryPolicy policy, Instant now) {
        for (LibraryReservation candidate : reservations.findAllByInstitutionIdAndStatusAndReadyNotificationSentAtIsNull(
            institutionId, LibraryReservationStatus.READY)) {
            LibraryReservation reservation = reservations.findByIdAndInstitutionIdForUpdate(
                    candidate.getId(), institutionId)
                .filter(row -> row.getStatus() == LibraryReservationStatus.READY
                    && row.getReadyNotificationSentAt() == null)
                .orElse(null);
            if (reservation == null) continue;
            LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(reservation.getCatalogueItemId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Reservation catalogue title is missing"));
            Student student = students.findByIdAndInstitutionId(reservation.getStudentId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Reservation student is missing"));
            notifications.queueLibraryEmail(institutionId, student.getAccountId(), student.getEmail(),
                "Library hold ready for pickup",
                "Your reservation for \"" + item.getTitle() + "\" is ready. Please pick it up by "
                    + reservation.getExpiresAt() + ".");
            reservation.markReadyNotificationSent();
        }
        Instant reminderCutoff = now.plusSeconds(Math.min(86400L, policy.getHoldPickupHours() * 1800L));
        for (LibraryReservation candidate : reservations.findAllByInstitutionIdAndStatusAndPickupReminderSentAtIsNull(
            institutionId, LibraryReservationStatus.READY)) {
            if (candidate.getExpiresAt().isAfter(reminderCutoff)) continue;
            LibraryReservation reservation = reservations.findByIdAndInstitutionIdForUpdate(
                    candidate.getId(), institutionId)
                .filter(row -> row.getStatus() == LibraryReservationStatus.READY
                    && row.getReadyNotificationSentAt() != null
                    && row.getPickupReminderSentAt() == null
                    && !row.getExpiresAt().isAfter(reminderCutoff))
                .orElse(null);
            if (reservation == null) continue;
            LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(reservation.getCatalogueItemId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Reservation catalogue title is missing"));
            Student student = students.findByIdAndInstitutionId(reservation.getStudentId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Reservation student is missing"));
            notifications.queueLibraryEmail(institutionId, student.getAccountId(), student.getEmail(),
                "Reminder: library hold expires soon",
                "Your reservation for \"" + item.getTitle() + "\" expires at " + reservation.getExpiresAt()
                    + ". Please collect it before then.");
            reservation.markPickupReminderSent();
        }
    }

    private void processLoanAutomation(Institution institution, LibraryPolicy policy, LibraryLoan candidate,
                                       LocalDate today) {
        UUID institutionId = institution.getId();
        LibraryLoan loan = loans.findByIdAndInstitutionIdForUpdate(candidate.getId(), institutionId)
            .filter(row -> row.getReturnedAt() == null)
            .orElse(null);
        if (loan == null) return;
        assessFines(institutionId, institution, policy, loan, today);
        long overdueDays = Math.max(0, ChronoUnit.DAYS.between(loan.getDueOn(), today));
        if (!today.isAfter(loan.getDueOn())
            && !today.isBefore(loan.getDueOn().minusDays(policy.getDueReminderDays()))) {
            queueLoanNotice(institutionId, loan, "DUE_REMINDER",
                "Library item due soon",
                "Your library loan is due on " + loan.getDueOn() + ". Please return or renew it before the due date.");
        }
        if (overdueDays >= policy.getFinalOverdueNoticeDays()) {
            queueLoanNotice(institutionId, loan, "OVERDUE_" + policy.getFinalOverdueNoticeDays(),
                "Final overdue notice",
                "Your library loan due on " + loan.getDueOn() + " is " + overdueDays
                    + " day(s) overdue. Please return it as soon as possible.");
        } else if (overdueDays >= policy.getSecondOverdueNoticeDays()) {
            queueLoanNotice(institutionId, loan, "OVERDUE_" + policy.getSecondOverdueNoticeDays(),
                "Overdue escalation",
                "Your library loan due on " + loan.getDueOn() + " is " + overdueDays
                    + " day(s) overdue. Please return it as soon as possible.");
        } else if (overdueDays >= policy.getFirstOverdueNoticeDays()) {
            queueLoanNotice(institutionId, loan, "OVERDUE_" + policy.getFirstOverdueNoticeDays(),
                "First overdue notice",
                "Your library loan due on " + loan.getDueOn() + " is " + overdueDays
                    + " day(s) overdue. Please return it as soon as possible.");
        }
    }

    private void queueLoanNotice(UUID institutionId, LibraryLoan loan, String eventType,
                                 String subject, String body) {
        if (automationEvents.existsByInstitutionIdAndLoanIdAndEventTypeAndDueOn(
            institutionId, loan.getId(), eventType, loan.getDueOn())) return;
        LibraryAutomationEvent event = new LibraryAutomationEvent(loan.getId(), eventType, loan.getDueOn());
        event.assignInstitutionId(institutionId);
        automationEvents.save(event);
        Student student = students.findByIdAndInstitutionId(loan.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan student is missing"));
        LibraryCopy copy = copies.findByIdAndInstitutionId(loan.getCopyId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan copy is missing"));
        LibraryCatalogueItem item = catalogue.findByIdAndInstitutionId(copy.getCatalogueItemId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Loan catalogue title is missing"));
        notifications.queueLibraryEmail(institutionId, student.getAccountId(), student.getEmail(), subject,
            body + " Title: \"" + item.getTitle() + "\".");
    }

    private void assessFines(UUID institutionId, Institution institution, LibraryPolicy policy,
                             LibraryLoan loan, LocalDate throughDate) {
        BigDecimal dailyFine = policy.getFinePerDay().setScale(4, RoundingMode.HALF_UP);
        if (dailyFine.signum() <= 0) return;
        LocalDate policyEffectiveDate = policy.getUpdatedAt()
            .atZone(ZoneId.of(institution.getTimezone())).toLocalDate();
        LocalDate firstChargeDate = loan.getDueOn().plusDays(policy.getFineGraceDays() + 1L)
            .isAfter(policyEffectiveDate) ? loan.getDueOn().plusDays(policy.getFineGraceDays() + 1L)
            : policyEffectiveDate;
        if (firstChargeDate.isAfter(throughDate)) return;
        LocalDate latestChargeDate = fineCharges.findTopByInstitutionIdAndLoanIdAndDueOnOrderByAssessedOnDesc(
                institutionId, loan.getId(), loan.getDueOn())
            .map(charge -> charge.getAssessedOn().plusDays(1))
            .orElse(firstChargeDate);
        LocalDate nextChargeDate = latestChargeDate.isAfter(firstChargeDate) ? latestChargeDate : firstChargeDate;
        String fineCurrency = policy.getFineCurrency() == null
            ? institution.getCurrency() : policy.getFineCurrency();
        BigDecimal totalCharged = fineCharges.totalForLoanAndCurrency(institutionId, loan.getId(), fineCurrency);
        for (LocalDate assessedOn = nextChargeDate; !assessedOn.isAfter(throughDate);
             assessedOn = assessedOn.plusDays(1)) {
            BigDecimal chargeAmount = dailyFine;
            if (policy.getFineCap() != null) {
                BigDecimal remaining = policy.getFineCap().subtract(totalCharged).max(BigDecimal.ZERO);
                if (remaining.signum() == 0) break;
                chargeAmount = chargeAmount.min(remaining);
            }
            if (chargeAmount.signum() <= 0 || fineCharges.existsByInstitutionIdAndLoanIdAndDueOnAndAssessedOn(
                institutionId, loan.getId(), loan.getDueOn(), assessedOn)) continue;
            LibraryFineCharge charge = new LibraryFineCharge(loan.getId(), loan.getDueOn(), assessedOn,
                chargeAmount, fineCurrency);
            charge.assignInstitutionId(institutionId);
            fineCharges.saveAndFlush(charge);
            Student student = students.findByIdAndInstitutionId(loan.getStudentId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Fine charge student is missing"));
            finance.postLibraryFine(institutionId, student.getId(), fineCurrency, chargeAmount,
                charge.getId(), "Library overdue fine for loan " + loan.getId() + " assessed " + assessedOn);
            totalCharged = totalCharged.add(chargeAmount);
        }
    }

    private void promoteNextReservation(UUID institutionId, LibraryCopy copy, LibraryPolicy policy, Instant now) {
        if (copy.getStatus() != LibraryCopyStatus.AVAILABLE) return;
        boolean alreadyHeld = reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
                institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.READY).stream()
            .anyMatch(reservation -> copy.getId().equals(reservation.getCopyId())
                && reservation.getExpiresAt().isAfter(now));
        if (alreadyHeld) return;
        for (LibraryReservation candidate : reservations.findAllByInstitutionIdAndCatalogueItemIdAndStatusOrderByRequestedAtAsc(
            institutionId, copy.getCatalogueItemId(), LibraryReservationStatus.PENDING)) {
            LibraryReservation reservation = reservations.findByIdAndInstitutionIdForUpdate(
                    candidate.getId(), institutionId)
                .filter(row -> row.getStatus() == LibraryReservationStatus.PENDING)
                .orElse(null);
            if (reservation == null) continue;
            if (!reservation.getExpiresAt().isAfter(now)) {
                reservation.expire();
                continue;
            }
            reservation.markReady(copy.getId(), policy.getHoldPickupHours());
            return;
        }
    }

    private LibraryDtos.LibraryPolicyResponse policyResponse(LibraryPolicy policy, Institution institution) {
        return new LibraryDtos.LibraryPolicyResponse(policy.getLoanDays(), policy.getMaxRenewals(),
            policy.getHoldPickupHours(), policy.getReservationExpiryDays(), policy.getDueReminderDays(),
            policy.getFirstOverdueNoticeDays(), policy.getSecondOverdueNoticeDays(),
            policy.getFinalOverdueNoticeDays(), policy.getFineGraceDays(), policy.getFinePerDay(),
            policy.getFineCap(), policy.getFineCurrency() == null ? institution.getCurrency() : policy.getFineCurrency(),
            policy.getUpdatedAt());
    }

    private LibraryPolicy policyFor(UUID institutionId) {
        return policies.findByInstitutionId(institutionId).orElseGet(LibraryPolicy::new);
    }

    private Institution requireInstitution(UUID institutionId) {
        return institutions.findById(institutionId)
            .orElseThrow(() -> new IllegalStateException("Current institution is missing"));
    }

    private LocalDate localToday(UUID institutionId) {
        return LocalDate.now(ZoneId.of(requireInstitution(institutionId).getTimezone()));
    }

    private LibraryDtos.CatalogueResponse toCatalogueResponse(LibraryCatalogueItem item) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return new LibraryDtos.CatalogueResponse(item.getId(), item.getTitle(), item.getAuthor(), item.getIsbn(),
            item.getPublisher(), item.getEdition(), item.getSubject(), item.getPublicationYear(),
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
        Institution institution = requireInstitution(institutionId);
        LocalDate today = LocalDate.now(ZoneId.of(institution.getTimezone()));
        long overdue = loan.getReturnedAt() == null && loan.getDueOn().isBefore(today)
            ? ChronoUnit.DAYS.between(loan.getDueOn(), today) : 0;
        List<LibraryDtos.FineTotal> fines = fineCharges.totalsByCurrencyForLoan(institutionId, loan.getId())
            .stream().map(row -> new LibraryDtos.FineTotal(row.getCurrency(), row.getTotal())).toList();
        return new LibraryDtos.LoanResponse(loan.getId(), copy.getBarcode(), item.getTitle(), student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(), loan.getIssuedAt(), loan.getDueOn(),
            loan.getRenewalCount(), overdue, fines, institution.getCurrency());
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
