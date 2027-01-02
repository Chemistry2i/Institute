package com.server.TIMS.identity.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.StaffDtos;
import com.server.TIMS.identity.api.StaffImportDtos;
import com.server.TIMS.identity.domain.StaffImportBatch;
import com.server.TIMS.identity.domain.StaffImportItem;
import com.server.TIMS.identity.domain.StaffImportItemStatus;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.StaffImportBatchRepository;
import com.server.TIMS.identity.repository.StaffImportItemRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffImportService {
    private static final int MAX_ROWS = 500;
    private static final long MAX_FILE_SIZE = 2_000_000L;
    private static final List<String> HEADERS = List.of(
        "employeeNumber", "firstName", "lastName", "email", "jobTitle", "employmentType",
        "startDate", "roleNames");

    private final StaffImportBatchRepository batches;
    private final StaffImportItemRepository items;
    private final UserAccountRepository users;
    private final StaffProfileRepository profiles;
    private final RoleRepository roles;
    private final AcademicUnitRepository academicUnits;
    private final StaffService staff;
    private final AuditService audit;
    private final TransactionTemplate transactions;

    public StaffImportService(StaffImportBatchRepository batches, StaffImportItemRepository items,
                              UserAccountRepository users, StaffProfileRepository profiles,
                              RoleRepository roles, AcademicUnitRepository academicUnits,
                              StaffService staff, AuditService audit,
                              PlatformTransactionManager transactionManager) {
        this.batches = batches;
        this.items = items;
        this.users = users;
        this.profiles = profiles;
        this.roles = roles;
        this.academicUnits = academicUnits;
        this.staff = staff;
        this.audit = audit;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public StaffImportDtos.BatchResponse preview(MultipartFile file, String idempotencyKey) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Choose a non-empty CSV file");
        if (file.getSize() > MAX_FILE_SIZE) throw new IllegalArgumentException("Import files must be smaller than 2 MB");
        String key = normalizeKey(idempotencyKey);
        byte[] content;
        try {
            content = file.getBytes();
        } catch (Exception exception) {
            throw new IllegalArgumentException("The CSV file could not be read");
        }
        String hash = hash(content);
        var existing = batches.findByInstitutionIdAndIdempotencyKey(institutionId, key);
        if (existing.isPresent()) {
            if (!existing.get().getPayloadHash().equals(hash)) {
                throw new IllegalArgumentException("Idempotency key was already used with different import data");
            }
            return response(existing.get(), institutionId);
        }

        List<String[]> rows = parseCsv(new String(content, StandardCharsets.UTF_8));
        if (rows.size() < 2) throw new IllegalArgumentException("The CSV must include a header and at least one staff row");
        if (rows.size() > MAX_ROWS + 1) throw new IllegalArgumentException("Import no more than 500 staff per batch");
        List<String> headers = java.util.Arrays.stream(rows.get(0))
            .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT)).toList();
        List<Integer> indexes = HEADERS.stream().map(header -> {
            int index = headers.indexOf(header.toLowerCase(Locale.ROOT));
            if (index < 0) throw new IllegalArgumentException("Missing required column: " + header);
            return index;
        }).toList();
        int phoneIndex = headers.indexOf("phone");
        int unitIndex = headers.indexOf("academicunitcode");

        String sourceName = file.getOriginalFilename();
        if (sourceName == null || sourceName.isBlank()) sourceName = "staff-import.csv";
        sourceName = sourceName.replaceAll("[\\\\p{Cntrl}]", "");
        if (sourceName.length() > 255) sourceName = sourceName.substring(0, 255);
        StaffImportBatch batch = new StaffImportBatch(key, hash, sourceName, actorId, rows.size() - 1);
        batch.assignInstitutionId(institutionId);
        batches.save(batch);

        Map<String, List<AcademicUnit>> unitsByCode = new HashMap<>();
        academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId).stream()
            .filter(AcademicUnit::isActive)
            .forEach(unit -> unitsByCode.computeIfAbsent(unit.getCode().toLowerCase(Locale.ROOT),
                ignored -> new ArrayList<>()).add(unit));
        Set<String> roleNames = new HashSet<>(roles.findAllByInstitutionIdIsNullOrInstitutionId(institutionId)
            .stream().map(role -> role.getName().toUpperCase(Locale.ROOT)).toList());
        Set<String> seenEmployeeNumbers = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        int valid = 0;
        int rejected = 0;
        for (int index = 1; index < rows.size(); index++) {
            String[] row = rows.get(index);
            String employeeNumber = value(row, indexes.get(0));
            String firstName = value(row, indexes.get(1));
            String lastName = value(row, indexes.get(2));
            String email = value(row, indexes.get(3)).toLowerCase(Locale.ROOT);
            String jobTitle = value(row, indexes.get(4));
            String employmentType = value(row, indexes.get(5));
            String startDateText = value(row, indexes.get(6));
            List<String> assignedRoles = splitRoles(value(row, indexes.get(7)));
            String phone = phoneIndex < 0 ? "" : value(row, phoneIndex);
            String unitCode = unitIndex < 0 ? "" : value(row, unitIndex);
            LocalDate startDate = null;
            UUID unitId = null;
            List<String> errors = new ArrayList<>();
            List<String> duplicateReasons = new ArrayList<>();

            if (employeeNumber.isBlank() || firstName.isBlank() || lastName.isBlank() || email.isBlank()
                || jobTitle.isBlank() || employmentType.isBlank() || startDateText.isBlank()
                || assignedRoles.isEmpty()) {
                errors.add("required values are missing");
            }
            if (employeeNumber.length() > 30 || firstName.length() > 80 || lastName.length() > 80
                || email.length() > 180 || jobTitle.length() > 100 || employmentType.length() > 30
                || phone.length() > 40 || unitCode.length() > 24) {
                errors.add("one or more values exceed the allowed field length");
            }
            if (!email.isBlank() && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                errors.add("email is invalid");
            }
            if (!startDateText.isBlank()) {
                try {
                    startDate = LocalDate.parse(startDateText);
                    if (startDate.isAfter(LocalDate.now())) errors.add("start date cannot be in the future");
                } catch (RuntimeException exception) {
                    errors.add("start date must use YYYY-MM-DD format");
                }
            }
            if (assignedRoles.stream().distinct().count() != assignedRoles.size()) {
                errors.add("role names must be unique");
            }
            for (String assignedRole : assignedRoles) {
                if (!roleNames.contains(assignedRole)) errors.add("role \"" + assignedRole + "\" is unavailable");
            }
            if (!unitCode.isBlank()) {
                List<AcademicUnit> matches = unitsByCode.getOrDefault(unitCode.toLowerCase(Locale.ROOT), List.of());
                if (matches.size() != 1) errors.add("active academic unit code \"" + unitCode + "\" was not found or is ambiguous");
                else unitId = matches.getFirst().getId();
            }
            if (!employeeNumber.isBlank()) {
                String normalized = employeeNumber.toLowerCase(Locale.ROOT);
                if (seenEmployeeNumbers.contains(normalized)) duplicateReasons.add("employee number is duplicated in this file");
                if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(employeeNumber, institutionId).isPresent()) {
                    duplicateReasons.add("employee number is already in use");
                }
            }
            if (!email.isBlank()) {
                if (seenEmails.contains(email)) duplicateReasons.add("email is duplicated in this file");
                if (users.existsByEmailIgnoreCase(email)) duplicateReasons.add("email is already in use");
            }

            StaffImportItem item = new StaffImportItem(batch.getId(), index + 1,
                blankToNull(employeeNumber), blankToNull(firstName), blankToNull(lastName), blankToNull(email),
                blankToNull(jobTitle), blankToNull(employmentType), startDate, blankToNull(phone),
                assignedRoles, blankToNull(unitCode), unitId);
            item.assignInstitutionId(institutionId);
            if (!errors.isEmpty()) {
                item.reject(String.join("; ", errors));
                rejected++;
            } else if (!duplicateReasons.isEmpty()) {
                item.skip(String.join("; ", duplicateReasons.stream().distinct().toList()));
                seenEmployeeNumbers.add(employeeNumber.toLowerCase(Locale.ROOT));
                seenEmails.add(email);
            } else {
                valid++;
                seenEmployeeNumbers.add(employeeNumber.toLowerCase(Locale.ROOT));
                seenEmails.add(email);
            }
            items.save(item);
        }
        batch.markPreviewed(valid, rejected);
        batches.save(batch);
        audit.record(actorId, "STAFF_IMPORT_PREVIEW", "STAFF_IMPORT", batch.getId().toString(),
            batch.getTotalRows() + " rows previewed");
        return response(batch, institutionId);
    }

    public StaffImportDtos.BatchResponse commit(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StaffImportBatch batch = batches.findByIdAndInstitutionId(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff import batch not found"));
        if (batch.getStatus() == com.server.TIMS.identity.domain.StaffImportStatus.COMPLETED) {
            return response(batch, institutionId);
        }
        List<UUID> itemIds = items.findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(institutionId, batchId)
            .stream().map(StaffImportItem::getId).toList();
        for (UUID itemId : itemIds) {
            try {
                transactions.executeWithoutResult(status -> createRow(itemId, batchId, institutionId));
            } catch (RuntimeException exception) {
                String message = exception instanceof IllegalArgumentException && exception.getMessage() != null
                    ? exception.getMessage() : "Staff account could not be created; retry this row";
                if (isDuplicateMessage(message)) {
                    transactions.executeWithoutResult(status -> skipRow(itemId, batchId, institutionId, message));
                } else {
                    transactions.executeWithoutResult(status -> failRow(itemId, batchId, institutionId, message));
                }
            }
        }
        StaffImportDtos.BatchResponse result = transactions.execute(status -> {
            StaffImportBatch current = batches.findByIdAndInstitutionIdForUpdate(batchId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Staff import batch not found"));
            int created = (int) items.countByInstitutionIdAndBatchIdAndStatus(
                institutionId, batchId, StaffImportItemStatus.CREATED);
            int skipped = (int) items.countByInstitutionIdAndBatchIdAndStatus(
                institutionId, batchId, StaffImportItemStatus.SKIPPED);
            int rejected = (int) items.countByInstitutionIdAndBatchIdAndStatus(
                institutionId, batchId, StaffImportItemStatus.REJECTED);
            int failed = (int) items.countByInstitutionIdAndBatchIdAndStatus(
                institutionId, batchId, StaffImportItemStatus.FAILED);
            current.setCounts(current.getValidRows(), created, skipped, rejected, failed);
            batches.save(current);
            audit.record(actorId, "STAFF_IMPORT_COMMIT", "STAFF_IMPORT", batchId.toString(),
                created + " created, " + skipped + " duplicates skipped, " + rejected + " rejected, "
                    + failed + " failed");
            return response(current, institutionId);
        });
        if (result == null) throw new IllegalStateException("Staff import did not produce a result");
        return result;
    }

    @Transactional(readOnly = true)
    public List<StaffImportDtos.BatchSummaryResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return batches.findTop50ByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(batch -> new StaffImportDtos.BatchSummaryResponse(batch.getId(), batch.getIdempotencyKey(),
                batch.getSourceFileName(), batch.getStatus(), batch.getCreatedAt(), batch.getCompletedAt(),
                batch.getTotalRows(), batch.getValidRows(), batch.getCreatedRows(),
                (int) items.countByInstitutionIdAndBatchIdAndStatus(
                    institutionId, batch.getId(), StaffImportItemStatus.SKIPPED),
                batch.getRejectedRows(), batch.getFailedRows())).toList();
    }

    @Transactional(readOnly = true)
    public StaffImportDtos.BatchResponse get(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffImportBatch batch = batches.findByIdAndInstitutionId(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff import batch not found"));
        return response(batch, institutionId);
    }

    private void createRow(UUID itemId, UUID batchId, UUID institutionId) {
        StaffImportItem item = items.findByIdAndInstitutionIdAndBatchIdForUpdate(itemId, institutionId, batchId)
            .orElseThrow(() -> new IllegalArgumentException("Staff import row not found"));
        if (item.getStatus() == StaffImportItemStatus.CREATED
            || item.getStatus() == StaffImportItemStatus.REJECTED
            || item.getStatus() == StaffImportItemStatus.SKIPPED) return;
        item.retry();
        if (item.getEmployeeNumber() == null || item.getFirstName() == null || item.getLastName() == null
            || item.getEmail() == null || item.getJobTitle() == null || item.getEmploymentType() == null
            || item.getStartDate() == null || item.getRoleNames().isEmpty()) {
            item.fail("Required import values are missing");
            items.save(item);
            return;
        }
        if (users.existsByEmailIgnoreCase(item.getEmail())) {
            item.skip("Email is already in use");
            items.save(item);
            return;
        }
        if (profiles.findByEmployeeNumberIgnoreCaseAndInstitutionId(item.getEmployeeNumber(), institutionId).isPresent()) {
            item.skip("Employee number is already in use");
            items.save(item);
            return;
        }
        if (item.getAcademicUnitId() != null
            && academicUnits.findByIdAndInstitutionId(item.getAcademicUnitId(), institutionId)
                .filter(AcademicUnit::isActive).isEmpty()) {
            item.fail("Academic unit is no longer active");
            items.save(item);
            return;
        }
        StaffDtos.Response created = staff.create(new StaffDtos.CreateRequest(item.getEmployeeNumber(),
            item.getFirstName(), item.getLastName(), item.getEmail(), item.getJobTitle(), null,
            item.getEmploymentType(), item.getStartDate(), item.getPhone(), item.getRoleNames(),
            item.getAcademicUnitId()));
        item.created(created.id());
        items.save(item);
    }

    private void failRow(UUID itemId, UUID batchId, UUID institutionId, String message) {
        StaffImportItem item = items.findByIdAndInstitutionIdAndBatchIdForUpdate(itemId, institutionId, batchId)
            .orElseThrow(() -> new IllegalArgumentException("Staff import row not found"));
        if (item.getStatus() != StaffImportItemStatus.CREATED
            && item.getStatus() != StaffImportItemStatus.REJECTED
            && item.getStatus() != StaffImportItemStatus.SKIPPED) {
            item.fail(message.length() > 1000 ? message.substring(0, 1000) : message);
            items.save(item);
        }
    }

    private void skipRow(UUID itemId, UUID batchId, UUID institutionId, String message) {
        StaffImportItem item = items.findByIdAndInstitutionIdAndBatchIdForUpdate(itemId, institutionId, batchId)
            .orElseThrow(() -> new IllegalArgumentException("Staff import row not found"));
        if (item.getStatus() != StaffImportItemStatus.CREATED
            && item.getStatus() != StaffImportItemStatus.REJECTED
            && item.getStatus() != StaffImportItemStatus.SKIPPED) {
            item.skip(message.length() > 1000 ? message.substring(0, 1000) : message);
            items.save(item);
        }
    }

    private boolean isDuplicateMessage(String message) {
        return message.toLowerCase(Locale.ROOT).matches(
            ".*(already in use|already exists|duplicate|unique constraint).*");
    }

    private StaffImportDtos.BatchResponse response(StaffImportBatch batch, UUID institutionId) {
        int skipped = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batch.getId(), StaffImportItemStatus.SKIPPED);
        List<StaffImportDtos.ItemResponse> rowResponses = items
            .findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(institutionId, batch.getId())
            .stream().map(item -> new StaffImportDtos.ItemResponse(item.getId(), item.getRowNumber(),
                item.getEmployeeNumber(), item.getFirstName(), item.getLastName(), item.getEmail(),
                item.getJobTitle(), item.getEmploymentType(), item.getStartDate(), item.getPhone(),
                item.getRoleNames(), item.getAcademicUnitCode(), item.getAcademicUnitId(),
                item.getStatus(), item.getErrorMessage(), item.getStaffAccountId())).toList();
        return new StaffImportDtos.BatchResponse(batch.getId(), batch.getIdempotencyKey(),
            batch.getSourceFileName(), batch.getStatus(), batch.getCreatedAt(), batch.getCompletedAt(),
            batch.getTotalRows(), batch.getValidRows(), batch.getCreatedRows(), skipped,
            batch.getRejectedRows(), batch.getFailedRows(), rowResponses);
    }

    private List<String> splitRoles(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return java.util.Arrays.stream(raw.split("\\|", -1))
            .map(value -> value.trim().toUpperCase(Locale.ROOT).replace(' ', '_'))
            .filter(value -> !value.isBlank()).toList();
    }

    private String normalizeKey(String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("An idempotency key is required");
        String normalized = key.trim();
        if (normalized.length() > 100) throw new IllegalArgumentException("Idempotency key must not exceed 100 characters");
        return normalized;
    }

    private String hash(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable");
        }
    }

    private List<String[]> parseCsv(String input) {
        List<String[]> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        boolean quoteClosed = false;
        input = input.replace("\uFEFF", "");
        for (int index = 0; index < input.length(); index++) {
            char character = input.charAt(index);
            if (quoted) {
                if (character == '"' && index + 1 < input.length() && input.charAt(index + 1) == '"') {
                    cell.append('"');
                    index++;
                } else if (character == '"') {
                    quoted = false;
                    quoteClosed = true;
                } else {
                    cell.append(character);
                }
            } else if (character == '"' && cell.length() == 0 && !quoteClosed) {
                quoted = true;
            } else if (character == '"') {
                throw new IllegalArgumentException("The CSV contains a quote inside an unquoted field");
            } else if (character == ',') {
                if (quoteClosed) quoteClosed = false;
                row.add(cell.toString());
                cell.setLength(0);
            } else if (character == '\n' || character == '\r') {
                if (quoteClosed) quoteClosed = false;
                if (character == '\r' && index + 1 < input.length() && input.charAt(index + 1) == '\n') index++;
                row.add(cell.toString());
                if (row.stream().anyMatch(value -> !value.trim().isEmpty())) rows.add(row.toArray(String[]::new));
                row = new ArrayList<>();
                cell.setLength(0);
            } else if (quoteClosed && !Character.isWhitespace(character)) {
                throw new IllegalArgumentException("The CSV contains characters after a quoted field");
            } else if (!quoteClosed) {
                cell.append(character);
            }
        }
        if (quoted) throw new IllegalArgumentException("The CSV file contains an unclosed quoted field");
        row.add(cell.toString());
        if (row.stream().anyMatch(value -> !value.trim().isEmpty())) rows.add(row.toArray(String[]::new));
        return rows;
    }

    private String value(String[] row, int index) {
        return index < row.length ? row[index].trim() : "";
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff-import actor is required");
    }
}
