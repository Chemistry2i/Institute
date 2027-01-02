package com.server.TIMS.student.application;

import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.operations.application.BackgroundJobService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.StudentImportDtos;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentImportBatch;
import com.server.TIMS.student.domain.StudentImportItem;
import com.server.TIMS.student.domain.StudentImportItemStatus;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.repository.StudentImportBatchRepository;
import com.server.TIMS.student.repository.StudentImportItemRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Year;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class StudentImportService {
    private static final int MAX_ROWS = 500;
    private static final long MAX_FILE_SIZE = 2_000_000L;
    private static final List<String> HEADERS =
        List.of("studentNumber", "firstName", "lastName", "email", "programmeCode", "admissionYear");

    private final StudentImportBatchRepository batches;
    private final StudentImportItemRepository items;
    private final StudentRepository students;
    private final ProgrammeRepository programmes;
    private final StudentStatusHistoryRepository statusHistory;
    private final AuditService audit;
    private final BackgroundJobService jobs;

    public StudentImportService(StudentImportBatchRepository batches, StudentImportItemRepository items,
                                StudentRepository students, ProgrammeRepository programmes,
                                StudentStatusHistoryRepository statusHistory, AuditService audit,
                                BackgroundJobService jobs) {
        this.batches = batches;
        this.items = items;
        this.students = students;
        this.programmes = programmes;
        this.statusHistory = statusHistory;
        this.audit = audit;
        this.jobs = jobs;
    }

    @Transactional
    public StudentImportDtos.BatchResponse preview(MultipartFile file, String idempotencyKey) {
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

        List<String[]> rows;
        try {
            rows = parseCsv(new String(content, StandardCharsets.UTF_8));
        } catch (IllegalArgumentException exception) {
            throw exception;
        }
        if (rows.size() < 2) throw new IllegalArgumentException("The CSV must include a header and at least one student row");
        if (rows.size() > MAX_ROWS + 1) throw new IllegalArgumentException("Import no more than 500 students per batch");
        List<String> headers = java.util.Arrays.stream(rows.get(0))
            .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT)).toList();
        List<Integer> indexes = new ArrayList<>();
        for (String header : HEADERS) {
            int index = headers.indexOf(header.toLowerCase(Locale.ROOT));
            if (index < 0) throw new IllegalArgumentException("Missing required column: " + header);
            indexes.add(index);
        }

        String sourceName = file.getOriginalFilename();
        if (sourceName == null || sourceName.isBlank()) sourceName = "student-import.csv";
        sourceName = sourceName.replaceAll("[\\\\p{Cntrl}]", "");
        if (sourceName.length() > 255) sourceName = sourceName.substring(0, 255);
        StudentImportBatch batch = new StudentImportBatch(key, hash, sourceName, actorId, rows.size() - 1);
        batch.assignInstitutionId(institutionId);
        batches.save(batch);
        var previewJob = jobs.create("STUDENT_IMPORT_PREVIEW", batch.getId().toString());
        jobs.start(previewJob.id());
        jobs.succeed(previewJob.id(), "CSV preview and row validation completed");

        Set<String> seenNumbers = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();
        int valid = 0;
        int rejected = 0;
        for (int index = 1; index < rows.size(); index++) {
            int rowNumber = index + 1;
            String[] row = rows.get(index);
            String studentNumber = value(row, indexes.get(0));
            String firstName = value(row, indexes.get(1));
            String lastName = value(row, indexes.get(2));
            String email = value(row, indexes.get(3));
            String programmeCode = value(row, indexes.get(4));
            String yearText = value(row, indexes.get(5));
            Integer admissionYear = null;
            List<String> errors = new ArrayList<>();
            List<String> duplicateReasons = new ArrayList<>();
            if (studentNumber.isBlank() || firstName.isBlank() || lastName.isBlank()
                || email.isBlank() || programmeCode.isBlank() || yearText.isBlank()) {
                errors.add("required values are missing");
            }
            if (!email.isBlank() && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                errors.add("email is invalid");
            }
            if (!yearText.isBlank()) {
                try {
                    admissionYear = Integer.parseInt(yearText);
                    if (admissionYear < 1900 || admissionYear > Year.now().getValue() + 1) {
                        errors.add("admission year is invalid");
                    }
                } catch (NumberFormatException exception) {
                    errors.add("admission year is invalid");
                }
            }
            if (!programmeCode.isBlank() && programmes.findByInstitutionIdAndCodeIgnoreCase(
                institutionId, programmeCode).filter(programme -> programme.isActive()).isEmpty()) {
                errors.add("active programme code \"" + programmeCode + "\" was not found");
            }
            if (!studentNumber.isBlank()) {
                String normalized = studentNumber.toLowerCase(Locale.ROOT);
                if (seenNumbers.contains(normalized)) duplicateReasons.add("student number is duplicated in this file");
                if (students.existsByInstitutionIdAndStudentNumberIgnoreCase(institutionId, studentNumber)) {
                    duplicateReasons.add("student number is already in use");
                }
            }
            if (!email.isBlank()) {
                String normalized = email.toLowerCase(Locale.ROOT);
                if (seenEmails.contains(normalized)) duplicateReasons.add("email is duplicated in this file");
                if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, email)) {
                    duplicateReasons.add("student email is already in use");
                }
            }
            StudentImportItem item = new StudentImportItem(batch.getId(), rowNumber,
                blankToNull(studentNumber), blankToNull(firstName), blankToNull(lastName),
                blankToNull(email), blankToNull(programmeCode), admissionYear);
            item.assignInstitutionId(institutionId);
            if (!errors.isEmpty()) {
                item.reject(String.join("; ", errors));
                rejected++;
            } else if (!duplicateReasons.isEmpty()) {
                item.skip(String.join("; ", duplicateReasons.stream().distinct().toList()));
                seenNumbers.add(studentNumber.toLowerCase(Locale.ROOT));
                seenEmails.add(email.toLowerCase(Locale.ROOT));
            } else {
                valid++;
                seenNumbers.add(studentNumber.toLowerCase(Locale.ROOT));
                seenEmails.add(email.toLowerCase(Locale.ROOT));
            }
            items.save(item);
        }
        batch.markPreviewed(valid, rejected);
        batches.save(batch);
        audit.record(actorId, "STUDENT_IMPORT_PREVIEW", "STUDENT_IMPORT", batch.getId().toString(),
            batch.getTotalRows() + " rows previewed");
        return response(batch, institutionId);
    }

    @Transactional
    public StudentImportDtos.BatchResponse commit(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StudentImportBatch batch = batches.findByIdAndInstitutionIdForUpdate(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student import batch not found"));
        if (batch.getStatus() != com.server.TIMS.student.domain.StudentImportStatus.PREVIEWED
            && batch.getStatus() != com.server.TIMS.student.domain.StudentImportStatus.PARTIALLY_IMPORTED
            && batch.getStatus() != com.server.TIMS.student.domain.StudentImportStatus.FAILED) {
            throw new IllegalArgumentException("Student import batch cannot be committed in its current state");
        }
        var commitJob = jobs.create("STUDENT_IMPORT_COMMIT", batchId.toString());
        jobs.start(commitJob.id());
        for (StudentImportItem item : items.findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(institutionId, batchId)) {
            if (item.getStatus() == StudentImportItemStatus.CREATED
                || item.getStatus() == StudentImportItemStatus.REJECTED
                || item.getStatus() == StudentImportItemStatus.SKIPPED) continue;
            try {
                if (item.getStudentNumber() == null || item.getFirstName() == null
                    || item.getLastName() == null || item.getEmail() == null
                    || item.getProgrammeCode() == null || item.getAdmissionYear() == null) {
                    item.fail("Required import values are missing");
                    continue;
                }
                if (students.existsByInstitutionIdAndStudentNumberIgnoreCase(institutionId, item.getStudentNumber())) {
                    item.skip("Student number is already in use");
                    continue;
                }
                if (students.existsByInstitutionIdAndEmailIgnoreCase(institutionId, item.getEmail())) {
                    item.skip("Student email is already in use");
                    continue;
                }
                var programme = programmes.findByInstitutionIdAndCodeIgnoreCase(institutionId, item.getProgrammeCode())
                    .filter(candidate -> candidate.isActive())
                    .orElse(null);
                if (programme == null) {
                    item.fail("Active programme code was not found");
                    continue;
                }
                Student student = new Student(item.getStudentNumber(), item.getFirstName(), item.getLastName(),
                    item.getEmail().toLowerCase(Locale.ROOT), programme.getId(), item.getAdmissionYear());
                student.assignInstitutionId(institutionId);
                students.save(student);
                StudentStatusHistory history = new StudentStatusHistory(student.getId(), null, StudentStatus.ACTIVE,
                    "Student created by durable CSV import", null, actorId);
                history.assignInstitutionId(institutionId);
                statusHistory.save(history);
                item.created(student.getId());
            } catch (Exception exception) {
                item.fail(exception instanceof IllegalArgumentException ? exception.getMessage()
                    : "Student could not be created");
            }
            items.save(item);
        }
        int created = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.CREATED);
        int rejected = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.REJECTED);
        int skipped = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.SKIPPED);
        int failed = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.FAILED);
        batch.setCounts(batch.getValidRows(), created, skipped, rejected, failed);
        batches.save(batch);
        audit.record(actorId, "STUDENT_IMPORT_COMMIT", "STUDENT_IMPORT", batchId.toString(),
            created + " created, " + skipped + " duplicates skipped, " + rejected + " rejected, "
                + failed + " failed");
        if (failed > 0) {
            jobs.fail(commitJob.id(), failed + " import row(s) failed", true);
        } else {
            jobs.succeed(commitJob.id(), created + " student(s) created; " + skipped
                + " duplicate row(s) skipped; " + rejected + " row(s) rejected");
        }
        return response(batch, institutionId);
    }

    @Transactional(readOnly = true)
    public List<StudentImportDtos.BatchResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return batches.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(batch -> response(batch, institutionId)).toList();
    }

    @Transactional(readOnly = true)
    public StudentImportDtos.BatchResponse get(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentImportBatch batch = batches.findByIdAndInstitutionId(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student import batch not found"));
        return response(batch, institutionId);
    }

    @Transactional
    public String exportRows(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StudentImportBatch batch = batches.findByIdAndInstitutionId(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student import batch not found"));
        StringBuilder csv = new StringBuilder(
            "rowNumber,studentNumber,firstName,lastName,email,programmeCode,admissionYear,status,errorMessage,studentId\n");
        for (var item : items.findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(institutionId, batchId)) {
            csv.append(csvRow(List.of(
                String.valueOf(item.getRowNumber()),
                item.getStudentNumber(),
                item.getFirstName(),
                item.getLastName(),
                item.getEmail(),
                item.getProgrammeCode(),
                item.getAdmissionYear() == null ? null : item.getAdmissionYear().toString(),
                item.getStatus().name(),
                item.getErrorMessage(),
                item.getStudentId() == null ? null : item.getStudentId().toString()
            ))).append('\n');
        }
        return csv.toString();
    }

    @Transactional
    public StudentImportDtos.BatchResponse reconcile(UUID batchId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        StudentImportBatch batch = batches.findByIdAndInstitutionIdForUpdate(batchId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student import batch not found"));
        int created = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.CREATED);
        int rejected = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.REJECTED);
        int skipped = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.SKIPPED);
        int failed = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batchId, StudentImportItemStatus.FAILED);
        batch.setCounts(batch.getValidRows(), created, skipped, rejected, failed);
        batches.save(batch);
        audit.record(actorId, "STUDENT_IMPORT_RECONCILE", "STUDENT_IMPORT", batchId.toString(),
            created + " created, " + skipped + " duplicates skipped, " + rejected + " rejected, "
                + failed + " failed");
        return response(batch, institutionId);
    }

    private String csvRow(List<String> values) {
        StringBuilder row = new StringBuilder();
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) row.append(',');
            String value = values.get(index) == null ? "" : values.get(index);
            row.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return row.toString();
    }

    private StudentImportDtos.BatchResponse response(StudentImportBatch batch, UUID institutionId) {
        List<StudentImportDtos.ItemResponse> rows = items
            .findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(institutionId, batch.getId())
            .stream().map(item -> new StudentImportDtos.ItemResponse(item.getId(), item.getRowNumber(),
                item.getStudentNumber(), item.getFirstName(), item.getLastName(), item.getEmail(),
                item.getProgrammeCode(), item.getAdmissionYear(), item.getStatus(),
                item.getErrorMessage(), item.getStudentId())).toList();
        int skipped = (int) items.countByInstitutionIdAndBatchIdAndStatus(
            institutionId, batch.getId(), StudentImportItemStatus.SKIPPED);
        return new StudentImportDtos.BatchResponse(batch.getId(), batch.getIdempotencyKey(),
            batch.getSourceFileName(), batch.getStatus(), batch.getCreatedAt(), batch.getCompletedAt(),
            batch.getTotalRows(), batch.getValidRows(), batch.getCreatedRows(), skipped,
            batch.getRejectedRows(), batch.getFailedRows(), rows);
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

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String value(String[] row, int index) {
        return index < row.length ? row[index].trim() : "";
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated student-import actor is required");
    }

    private List<String[]> parseCsv(String input) {
        List<String[]> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        input = input.replace("\uFEFF", "");
        for (int index = 0; index < input.length(); index++) {
            char character = input.charAt(index);
            if (quoted) {
                if (character == '"' && index + 1 < input.length() && input.charAt(index + 1) == '"') {
                    cell.append('"');
                    index++;
                } else if (character == '"') {
                    quoted = false;
                } else {
                    cell.append(character);
                }
            } else if (character == '"' && cell.length() == 0) {
                quoted = true;
            } else if (character == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (character == '\n' || character == '\r') {
                if (character == '\r' && index + 1 < input.length() && input.charAt(index + 1) == '\n') index++;
                row.add(cell.toString());
                if (row.stream().anyMatch(value -> !value.trim().isEmpty())) rows.add(row.toArray(String[]::new));
                row = new ArrayList<>();
                cell.setLength(0);
            } else {
                cell.append(character);
            }
        }
        if (quoted) throw new IllegalArgumentException("The CSV file contains an unclosed quoted field");
        row.add(cell.toString());
        if (row.stream().anyMatch(value -> !value.trim().isEmpty())) rows.add(row.toArray(String[]::new));
        return rows;
    }
}
