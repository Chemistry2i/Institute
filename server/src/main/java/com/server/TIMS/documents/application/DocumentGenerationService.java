package com.server.TIMS.documents.application;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.documents.domain.DocumentBrandingAsset;
import com.server.TIMS.documents.domain.DocumentTemplate;
import com.server.TIMS.documents.domain.IssuedDocument;
import com.server.TIMS.documents.repository.DocumentBrandingAssetRepository;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class DocumentGenerationService {
    private final DocumentBrandingAssetRepository brandingAssets;
    private final DocumentStorageService documentStorage;

    public DocumentGenerationService(DocumentBrandingAssetRepository brandingAssets,
                                     DocumentStorageService documentStorage) {
        this.brandingAssets = brandingAssets;
        this.documentStorage = documentStorage;
    }

    public byte[] renderTemplatePdf(DocumentTemplate template, IssuedDocument issued) {
        return renderTemplatePdf(template, issued, null);
    }

    public byte[] renderTemplatePdf(DocumentTemplate template, IssuedDocument issued, byte[] verificationQrPng) {
        String date = DateTimeFormatter.ISO_LOCAL_DATE.format(
            issued.getIssuedAt().atZone(ZoneId.of("UTC")).toLocalDate());
        return renderPdfWithVariables(template, issued.getReference(), Map.of(
            "studentName", issued.getStudentName(),
            "studentNumber", issued.getStudentNumber(),
            "issuedDate", date,
            "documentReference", issued.getReference()
        ), verificationQrPng);
    }

    public byte[] renderPdfWithVariables(DocumentTemplate template, String reference, Map<String, String> variables) {
        return renderPdfWithVariables(template, reference, variables, null);
    }

    public byte[] renderPdfWithVariables(DocumentTemplate template, String reference, Map<String, String> variables,
                                         byte[] verificationQrPng) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, output);
            document.open();
            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 11);
            Font small = new Font(Font.HELVETICA, 9);

            if (template.getLogoAssetId() != null) {
                UUID institutionId = TenantContext.requireInstitutionId();
                DocumentBrandingAsset asset = brandingAssets.findByIdAndInstitutionId(template.getLogoAssetId(), institutionId)
                    .orElseThrow(() -> new IllegalArgumentException("Branding asset not found"));
                byte[] imageBytes = documentStorage.retrieve(asset.getStorageKey(), asset.getCloudinaryPublicId(),
                    asset.getCloudinaryResourceType(), asset.getCloudinaryFormat(), asset.getCloudinaryVersion());
                if (!Objects.equals(asset.getSha256Hash(), sha256(imageBytes))
                    || asset.getFileSize() != imageBytes.length) {
                    throw new IllegalStateException("The branding image failed its integrity check");
                }
                Image logo = Image.getInstance(imageBytes);
                logo.scaleToFit(140, 70);
                logo.setAlignment(Element.ALIGN_CENTER);
                document.add(logo);
            }

            Paragraph institution = new Paragraph(template.getInstitutionName(), titleFont);
            institution.setAlignment(Element.ALIGN_CENTER);
            document.add(institution);
            if (template.getInstitutionAddress() != null) {
                Paragraph address = new Paragraph(template.getInstitutionAddress(), small);
                address.setAlignment(Element.ALIGN_CENTER);
                document.add(address);
            }
            if (template.getHeaderText() != null) {
                document.add(new Paragraph(template.getHeaderText(), small));
            }
            document.add(new Chunk(new LineSeparator()));
            document.add(new Paragraph("REFERENCE: " + reference, small));
            document.add(new Paragraph(variables.getOrDefault("documentTitle", template.getDocumentTitle()), titleFont));

            String body = template.getBodyText();
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                body = body.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
            }
            for (String line : body.split("\\R", -1)) {
                document.add(new Paragraph(line.isBlank() ? " " : line, normal));
            }
            String offerDetails = variables.get("offerDetails");
            String templateContent = template.getBodyText()
                + Objects.toString(template.getFooterText(), "");
            boolean templateHasCompleteOfferDetails = templateContent.contains("{{offerDetails}}")
                || (templateContent.contains("{{programmeName}}")
                    && templateContent.contains("{{intake}}")
                    && templateContent.contains("{{offerExpiresOn}}"));
            if (offerDetails != null && !templateHasCompleteOfferDetails) {
                document.add(Chunk.NEWLINE);
                document.add(new Paragraph("ADMISSION OFFER DETAILS",
                    new Font(Font.HELVETICA, 10, Font.BOLD)));
                for (String detail : offerDetails.split("\\R")) {
                    if (!detail.isBlank()) document.add(new Paragraph(detail, normal));
                }
            }
            String documentStatuses = variables.get("documentStatuses");
            boolean templateHasDocumentStatuses = templateContent.contains("{{documentStatuses}}");
            if (documentStatuses != null && !templateHasDocumentStatuses) {
                document.add(Chunk.NEWLINE);
                document.add(new Paragraph("APPLICATION DOCUMENT STATUS",
                    new Font(Font.HELVETICA, 10, Font.BOLD)));
                for (String status : documentStatuses.split("\\R")) {
                    if (!status.isBlank()) {
                        Paragraph paragraph = new Paragraph("- " + status, normal);
                        paragraph.setIndentationLeft(10);
                        document.add(paragraph);
                    }
                }
            }
            document.add(Chunk.NEWLINE);
            Paragraph signature = new Paragraph(template.getSignatureLabel(), normal);
            signature.setAlignment(Element.ALIGN_RIGHT);
            document.add(signature);
            if (template.getFooterText() != null) {
                String footerText = template.getFooterText();
                for (Map.Entry<String, String> entry : variables.entrySet()) {
                    footerText = footerText.replace("{{" + entry.getKey() + "}}", entry.getValue() == null ? "" : entry.getValue());
                }
                Paragraph footer = new Paragraph(footerText, small);
                footer.setAlignment(Element.ALIGN_CENTER);
                document.add(footer);
            }
            addVerificationQr(document, verificationQrPng, small);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Issued PDF could not be generated", exception);
        }
    }

    public byte[] renderPlainInstitutionalPdf(String institutionName, String institutionAddress,
                                              String headerText, String documentTitle, String reference,
                                              List<String> bodyLines, String signatureLabel, String footerText) {
        return renderPlainInstitutionalPdf(institutionName, institutionAddress, headerText, documentTitle,
            reference, bodyLines, signatureLabel, footerText, null, null);
    }

    public byte[] renderPlainInstitutionalPdf(String institutionName, String institutionAddress,
                                              String headerText, String documentTitle, String reference,
                                              List<String> bodyLines, String signatureLabel, String footerText,
                                              byte[] verificationQrPng, byte[] barcodePng) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, output);
            document.open();
            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 11);
            Font small = new Font(Font.HELVETICA, 9);

            Paragraph institution = new Paragraph(institutionName, titleFont);
            institution.setAlignment(Element.ALIGN_CENTER);
            document.add(institution);
            if (institutionAddress != null && !institutionAddress.isBlank()) {
                Paragraph address = new Paragraph(institutionAddress, small);
                address.setAlignment(Element.ALIGN_CENTER);
                document.add(address);
            }
            if (headerText != null && !headerText.isBlank()) {
                document.add(new Paragraph(headerText, small));
            }
            document.add(new Chunk(new LineSeparator()));
            document.add(new Paragraph("REFERENCE: " + reference, small));
            document.add(new Paragraph(documentTitle, titleFont));
            document.add(Chunk.NEWLINE);
            for (String line : bodyLines) {
                document.add(new Paragraph(line == null || line.isBlank() ? " " : line, normal));
            }
            if (signatureLabel != null && !signatureLabel.isBlank()) {
                document.add(Chunk.NEWLINE);
                Paragraph signature = new Paragraph(signatureLabel, normal);
                signature.setAlignment(Element.ALIGN_RIGHT);
                document.add(signature);
            }
            if (footerText != null && !footerText.isBlank()) {
                Paragraph footer = new Paragraph(footerText, small);
                footer.setAlignment(Element.ALIGN_CENTER);
                document.add(footer);
            }
            if (barcodePng != null) {
                document.add(new Paragraph("Barcode", small));
                Image barcode = Image.getInstance(barcodePng);
                barcode.scaleToFit(260, 70);
                barcode.setAlignment(Element.ALIGN_CENTER);
                document.add(barcode);
            }
            addVerificationQr(document, verificationQrPng, small);
            document.close();
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Institutional PDF could not be generated", exception);
        }
    }

    private void addVerificationQr(Document document, byte[] verificationQrPng, Font small) throws Exception {
        if (verificationQrPng == null || verificationQrPng.length == 0) return;
        Paragraph label = new Paragraph("Scan to verify", small);
        label.setAlignment(Element.ALIGN_CENTER);
        document.add(label);
        Image qr = Image.getInstance(verificationQrPng);
        qr.scaleToFit(90, 90);
        qr.setAlignment(Element.ALIGN_CENTER);
        document.add(qr);
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
