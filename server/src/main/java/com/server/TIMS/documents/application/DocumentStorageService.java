package com.server.TIMS.documents.application;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

@Service
public class DocumentStorageService {
    private static final long MAX_FILE_SIZE = 10_000_000L;
    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentStorageService.class);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private final Path legacyRoot;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;
    private final String folder;
    private final Cloudinary cloudinary;
    private final AntivirusScanner antivirusScanner;

    public DocumentStorageService(
        @Value("${app.documents.storage-directory:./var/admissions-documents}") String directory,
        @Value("${app.documents.cloudinary.cloud-name:}") String cloudName,
        @Value("${app.documents.cloudinary.api-key:}") String apiKey,
        @Value("${app.documents.cloudinary.api-secret:}") String apiSecret,
        @Value("${app.documents.cloudinary.folder:tims/documents}") String folder,
        AntivirusScanner antivirusScanner
    ) {
        this.legacyRoot = Path.of(directory).toAbsolutePath().normalize();
        this.cloudName = cloudName.trim();
        this.apiKey = apiKey.trim();
        this.apiSecret = apiSecret.trim();
        this.folder = folder.trim();
        this.antivirusScanner = antivirusScanner;
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
            "cloud_name", this.cloudName,
            "api_key", this.apiKey,
            "api_secret", this.apiSecret,
            "secure", true
        ));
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
            throw new IllegalArgumentException("The uploaded document could not be read", exception);
        }
        String contentType = validateContent(extension, content);
        antivirusScanner.scan(content);
        String originalName = Path.of(upload.getOriginalFilename() == null ? "document" : upload.getOriginalFilename())
            .getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (originalName.isBlank() || originalName.startsWith(".")) originalName = "document" + extension;
        return storeCloudinary(content, originalName.substring(0, Math.min(originalName.length(), 255)),
            contentType, extension);
    }

    public StoredDocument storeBrandingImage(MultipartFile upload) {
        String extension = extension(upload.getOriginalFilename());
        if (!".jpg".equals(extension) && !".jpeg".equals(extension) && !".png".equals(extension)) {
            throw new IllegalArgumentException("Branding assets must be PNG or JPEG images");
        }
        try (ImageInputStream imageStream = ImageIO.createImageInputStream(upload.getInputStream())) {
            if (imageStream == null) throw new IllegalArgumentException("The branding image could not be decoded");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageStream);
            if (!readers.hasNext()) throw new IllegalArgumentException("The branding image could not be decoded");
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageStream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > 5000 || height > 5000
                    || (long) width * height > 16_000_000L) {
                    throw new IllegalArgumentException("Branding images must not exceed 16 megapixels");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("The branding image could not be decoded", exception);
        }
        return store(upload);
    }

    public StoredDocument storePdf(String originalName, byte[] content) {
        return storePdf(originalName, content, false);
    }

    public StoredDocument storePdfWithLocalFallback(String originalName, byte[] content) {
        return storePdf(originalName, content, true);
    }

    private StoredDocument storePdf(String originalName, byte[] content, boolean localFallback) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("PDF content is empty");
        }
        if (content.length > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Issued PDFs must be no larger than 10 MB");
        }
        if (!startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-' })) {
            throw new IllegalArgumentException("Generated file is not a PDF");
        }
        String safeName = (originalName == null ? "issued-document.pdf" : originalName)
            .replaceAll("[\\p{Cntrl}]", "");
        if (!safeName.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) safeName += ".pdf";
        if (localFallback && !isCloudinaryConfigured()) {
            return storeGeneratedPdfLocally(safeName, content);
        }
        return storeCloudinary(content, safeName, "application/pdf", ".pdf");
    }

    private StoredDocument storeGeneratedPdfLocally(String fileName, byte[] content) {
        String key = UUID.randomUUID() + ".pdf";
        Path target = resolve(key);
        boolean created = false;
        try {
            Files.createDirectories(legacyRoot);
            try {
                Files.createFile(target, PosixFilePermissions.asFileAttribute(
                    PosixFilePermissions.fromString("rw-------")));
            } catch (UnsupportedOperationException exception) {
                Files.createFile(target);
            }
            created = true;
            Files.write(target, content, StandardOpenOption.WRITE);
            return new StoredDocument(key, fileName, "application/pdf", content.length,
                null, null, null, "pdf", 0L);
        } catch (IOException exception) {
            if (created) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw new IllegalStateException("The generated PDF could not be stored locally", exception);
        }
    }

    public byte[] retrieve(String key, String publicId, String resourceType, String format, Long version) {
        if (publicId == null || publicId.isBlank()) {
            try {
                return Files.readAllBytes(resolve(key));
            } catch (IOException exception) {
                throw new IllegalStateException("The legacy document could not be read", exception);
            }
        }
        requireCloudinaryConfiguration();
        boolean raw = "raw".equals(resourceType);
        if (resourceType == null || (!raw && (format == null || format.isBlank())) || version == null) {
            throw new IllegalStateException("Cloudinary document metadata is incomplete");
        }
        String signedUrl;
        try {
            var url = cloudinary.url()
                .resourceType(resourceType)
                .type(deliveryType(resourceType))
                .version(Long.toString(version))
                .signed(true);
            if (!raw && format != null && !format.isBlank()) {
                url.format(format);
            }
            signedUrl = url.generate(publicId);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("A secure Cloudinary document URL could not be generated", exception);
        }

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(signedUrl))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Cloudinary document retrieval failed with HTTP " + response.statusCode());
            }
            if (response.body().length > MAX_FILE_SIZE) {
                throw new IllegalStateException("The retrieved Cloudinary document exceeds the 10 MB limit");
            }
            return response.body();
        } catch (IOException exception) {
            throw new IllegalStateException("The Cloudinary document could not be retrieved", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Cloudinary document retrieval was interrupted", exception);
        }
    }

    public Path resolve(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Invalid document storage key");
        }
        Path target = legacyRoot.resolve(key).normalize();
        if (!target.startsWith(legacyRoot)) throw new IllegalArgumentException("Invalid document storage key");
        return target;
    }

    public Path resolveRoot() {
        return legacyRoot;
    }

    public boolean isCloudinaryConfigured() {
        return !cloudName.isBlank() && !apiKey.isBlank() && !apiSecret.isBlank() && !folder.isBlank();
    }

    public void delete(String key, String publicId, String resourceType) {
        if (publicId != null && !publicId.isBlank()) {
            requireCloudinaryConfiguration();
            try {
                Map result = cloudinary.uploader().destroy(publicId, ObjectUtils.asMap(
                    "resource_type", resourceType,
                    "type", deliveryType(resourceType),
                    "invalidate", true
                ));
                if (!"ok".equals(result.get("result"))) {
                    throw new IllegalStateException("Cloudinary did not confirm document deletion");
                }
            } catch (IOException exception) {
                throw new IllegalStateException("The replaced Cloudinary document could not be removed", exception);
            } catch (RuntimeException exception) {
                throw new IllegalStateException("The replaced Cloudinary document could not be removed", exception);
            }
            return;
        }
        if (key == null) return;
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new IllegalStateException("The replaced legacy document could not be removed", exception);
        }
    }

    private StoredDocument storeCloudinary(byte[] content, String fileName, String contentType, String extension) {
        requireCloudinaryConfiguration();
        String resourceType = extension.equals(".pdf") ? "raw" : "image";
        String uploadedPublicId = UUID.randomUUID().toString();
        if ("raw".equals(resourceType)) uploadedPublicId += extension;
        try {
            Map result = cloudinary.uploader().upload(content, ObjectUtils.asMap(
                "resource_type", resourceType,
                "type", deliveryType(resourceType),
                "folder", folder,
                "public_id", uploadedPublicId,
                "filename", fileName,
                "headers", "X-Robots-Tag: noindex",
                "overwrite", false,
                "unique_filename", false,
                "use_filename", false
            ));
            String secureUrl = requiredString(result, "secure_url");
            String publicId = requiredString(result, "public_id");
            String uploadedResourceType = requiredString(result, "resource_type");
            String format = "raw".equals(uploadedResourceType)
                ? extension.substring(1).toLowerCase(java.util.Locale.ROOT)
                : requiredString(result, "format");
            long version = requiredLong(result, "version");
            return new StoredDocument(UUID.randomUUID() + extension, fileName, contentType, content.length,
                secureUrl, publicId, uploadedResourceType, format, version);
        } catch (IOException exception) {
            logCloudinaryUploadFailure(exception);
            throw new IllegalStateException("The document could not be stored in Cloudinary", exception);
        } catch (RuntimeException exception) {
            logCloudinaryUploadFailure(exception);
            throw new IllegalStateException("The document could not be stored in Cloudinary", exception);
        }
    }

    private void logCloudinaryUploadFailure(Exception exception) {
        String detail = exception.getMessage() == null ? "" : exception.getMessage();
        if (!apiKey.isBlank()) detail = detail.replace(apiKey, "[redacted]");
        if (!apiSecret.isBlank()) detail = detail.replace(apiSecret, "[redacted]");
        detail = detail.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (detail.length() > 500) detail = detail.substring(0, 500);
        LOGGER.error("Cloudinary document upload failed ({}): {}",
            exception.getClass().getSimpleName(), detail);
    }

    private String deliveryType(String resourceType) {
        return "raw".equals(resourceType) ? "private" : "authenticated";
    }

    private void requireCloudinaryConfiguration() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank() || folder.isBlank()) {
            throw new IllegalStateException(
                "Cloudinary document storage is not configured; set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET");
        }
    }

    private String requiredString(Map result, String field) {
        Object value = result.get(field);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalStateException("Cloudinary response is missing " + field);
        }
        return text;
    }

    private long requiredLong(Map result, String field) {
        Object value = result.get(field);
        if (value instanceof Number number) return number.longValue();
        throw new IllegalStateException("Cloudinary response is missing " + field);
    }

    private String extension(String originalName) {
        String name = originalName == null ? "" : Path.of(originalName).getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        String extension = name.lastIndexOf('.') < 0 ? "" : name.substring(name.lastIndexOf('.'));
        if (!extension.matches("\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Only PDF, JPG, JPEG, and PNG documents are accepted");
        }
        return extension;
    }

    private String validateContent(String extension, byte[] content) {
        boolean valid = switch (extension) {
            case ".pdf" -> startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-'}) && !containsDangerousPdfDirectives(content);
            case ".jpg", ".jpeg" -> content.length >= 3 && (content[0] & 0xff) == 0xff
                && (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff && isValidImagePayload(content);
            case ".png" -> startsWith(content, new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}) && isValidImagePayload(content);
            default -> false;
        };
        if (!valid) throw new IllegalArgumentException("The uploaded file failed security/content validation");
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    private boolean containsDangerousPdfDirectives(byte[] content) {
        String text = new String(content, java.nio.charset.StandardCharsets.ISO_8859_1);
        for (String directive : java.util.List.of("/JavaScript", "/JS", "/Launch", "/RichMedia", "/EmbeddedFile", "/SubmitForm", "/ImportData")) {
            if (text.contains(directive)) return true;
        }
        return false;
    }

    private boolean isValidImagePayload(byte[] content) {
        try (ImageInputStream imageStream = ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(content))) {
            if (imageStream == null) return false;
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageStream);
            if (!readers.hasNext()) return false;
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageStream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                return width > 0 && height > 0 && width <= 5000 && height <= 5000 && (long) width * height <= 16_000_000L;
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            return false;
        }
    }

    private boolean startsWith(byte[] bytes, byte[] signature) {
        if (bytes.length < signature.length) return false;
        for (int index = 0; index < signature.length; index++) {
            if (bytes[index] != signature[index]) return false;
        }
        return true;
    }

    public record StoredDocument(String key, String fileName, String contentType, long size,
                                String secureUrl, String publicId, String resourceType,
                                String format, long version) {}

    public record StoredFile(byte[] content, String fileName, String contentType) {}
}
