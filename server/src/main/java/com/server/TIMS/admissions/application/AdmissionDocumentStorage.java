package com.server.TIMS.admissions.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class AdmissionDocumentStorage {
    private static final long MAX_FILE_SIZE = 10_000_000L;
    private final Path root;

    public AdmissionDocumentStorage(@Value("${app.admissions.document-directory:./var/admissions-documents}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public StoredDocument store(MultipartFile upload) {
        if (upload.isEmpty() || upload.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Documents must be non-empty and no larger than 10 MB");
        }
        String extension = extension(upload.getOriginalFilename());
        byte[] content;
        try {
            content = upload.getBytes();
        } catch (IOException exception) {
            throw new IllegalArgumentException("The uploaded document could not be read");
        }
        String contentType = validateContent(extension, content);
        String key = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(root);
            Files.write(root.resolve(key), content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new IllegalStateException("The uploaded document could not be stored", exception);
        }
        String originalName = Path.of(upload.getOriginalFilename() == null ? "document" : upload.getOriginalFilename())
            .getFileName().toString().replaceAll("[\\p{Cntrl}]", "");
        if (originalName.isBlank()) originalName = "document" + extension;
        return new StoredDocument(key, originalName.substring(0, Math.min(originalName.length(), 255)), contentType, content.length);
    }

    public Path resolve(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Invalid document storage key");
        }
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid document storage key");
        return target;
    }

    public void delete(String key) {
        if (key == null) return;
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new IllegalStateException("The replaced document could not be removed", exception);
        }
    }

    private String extension(String originalName) {
        String name = originalName == null ? "" : Path.of(originalName).getFileName().toString().toLowerCase();
        String extension = name.lastIndexOf('.') < 0 ? "" : name.substring(name.lastIndexOf('.'));
        if (!extension.matches("\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Only PDF, JPG, JPEG, and PNG documents are accepted");
        }
        return extension;
    }

    private String validateContent(String extension, byte[] content) {
        boolean valid = switch (extension) {
            case ".pdf" -> startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-'});
            case ".jpg", ".jpeg" -> content.length >= 3 && (content[0] & 0xff) == 0xff
                && (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff;
            case ".png" -> startsWith(content, new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
            default -> false;
        };
        if (!valid) throw new IllegalArgumentException("The uploaded file does not match its PDF or image extension");
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    private boolean startsWith(byte[] bytes, byte[] signature) {
        if (bytes.length < signature.length) return false;
        for (int index = 0; index < signature.length; index++) {
            if (bytes[index] != signature[index]) return false;
        }
        return true;
    }

    public record StoredDocument(String key, String fileName, String contentType, long size) {}
}
