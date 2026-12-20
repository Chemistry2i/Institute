package com.server.TIMS.notifications.application;

import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders plain-text notification and authentication messages into responsive,
 * inline-CSS HTML emails branded with the active institution's colors and contact details.
 */
@Component
public class BrandedEmailTemplateRenderer {
    private static final Pattern URL_PATTERN = Pattern.compile("(https?://\\S+)");
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b(\\d{6})\\b");

    private InstitutionRepository institutions;

    @Autowired(required = false)
    public void setInstitutionRepository(InstitutionRepository institutions) {
        this.institutions = institutions;
    }

    public String renderHtml(String subject, String plainBody) {
        return renderHtml(subject, plainBody, null);
    }

    public String renderHtml(String subject, String plainBody, String explicitInstitutionName) {
        Institution inst = currentInstitution();
        String instName = explicitInstitutionName != null && !explicitInstitutionName.isBlank()
            ? explicitInstitutionName
            : (inst != null && inst.getName() != null ? inst.getName() : "TIMS — Tertiary Institution Management System");
        String shortName = inst != null && inst.getShortName() != null && !inst.getShortName().isBlank()
            ? inst.getShortName() : "TIMS";
        String primary = sanitizeHex(inst != null ? inst.getThemePrimaryColor() : null, "#174A84");
        String secondary = sanitizeHex(inst != null ? inst.getThemeSecondaryColor() : null, "#16856B");
        String contactLine = buildContactLine(inst);

        String safeSubject = HtmlUtils.htmlEscape(subject == null || subject.isBlank() ? "Notification" : subject.trim());
        String bodyHtml = formatBodyBlocks(plainBody == null ? "" : plainBody, primary);

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>%s</title>
            </head>
            <body style="margin:0;padding:0;background-color:#f1f5f9;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#1e293b;-webkit-font-smoothing:antialiased;">
              <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#f1f5f9;padding:32px 16px;">
                <tr>
                  <td align="center">
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="max-width:600px;background-color:#ffffff;border-radius:14px;overflow:hidden;border:1px solid #e2e8f0;box-shadow:0 8px 24px rgba(15,23,42,0.06);">
                      <tr>
                        <td style="background:linear-gradient(135deg, %s 0%%, %s 100%%);background-color:%s;padding:28px 32px;color:#ffffff;">
                          <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0">
                            <tr>
                              <td>
                                <span style="display:inline-block;padding:4px 10px;border-radius:999px;background-color:rgba(255,255,255,0.18);color:#ffffff;font-size:11px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;">%s</span>
                                <h1 style="margin:12px 0 4px;font-size:20px;line-height:1.3;font-weight:700;color:#ffffff;">%s</h1>
                                <p style="margin:0;font-size:13px;line-height:1.45;color:rgba(255,255,255,0.88);">%s</p>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:32px 32px 24px;font-size:15px;line-height:1.65;color:#334155;">
                          %s
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:20px 32px 28px;background-color:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;line-height:1.6;color:#64748b;">
                          <p style="margin:0 0 6px;font-weight:600;color:#334155;">%s</p>
                          %s
                          <p style="margin:10px 0 0;font-size:11px;color:#94a3b8;">This is an automated message from TIMS. If you did not expect this email, please disregard it or contact your institution administrator. &copy; %d %s.</p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(
            safeSubject,
            primary, secondary, primary,
            HtmlUtils.htmlEscape(shortName),
            safeSubject,
            HtmlUtils.htmlEscape(instName),
            bodyHtml,
            HtmlUtils.htmlEscape(instName),
            contactLine.isBlank() ? "" : "<p style=\"margin:0;\">" + HtmlUtils.htmlEscape(contactLine) + "</p>",
            Year.now().getValue(),
            HtmlUtils.htmlEscape(shortName)
        );
    }

    private String formatBodyBlocks(String plainBody, String primaryColor) {
        String normalized = plainBody.replace("\r\n", "\n").trim();
        if (normalized.isEmpty()) {
            return "<p style=\"margin:0;\">No additional details were provided.</p>";
        }

        String[] paragraphs = normalized.split("\\n{2,}");
        StringBuilder out = new StringBuilder();
        List<String> extractedUrls = new ArrayList<>();
        List<String> extractedCodes = new ArrayList<>();

        for (String rawBlock : paragraphs) {
            String block = rawBlock.trim();
            if (block.isEmpty()) continue;

            Matcher urlMatcher = URL_PATTERN.matcher(block);
            while (urlMatcher.find()) {
                extractedUrls.add(urlMatcher.group(1));
            }
            Matcher otpMatcher = OTP_PATTERN.matcher(block);
            while (otpMatcher.find()) {
                String candidate = otpMatcher.group(1);
                if (!block.contains("http") && !extractedCodes.contains(candidate)) {
                    extractedCodes.add(candidate);
                }
            }

            String[] lines = block.split("\\n");
            boolean isKeyValueBlock = lines.length > 1 && allKeyValues(lines);
            if (isKeyValueBlock) {
                out.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:0 0 16px;background-color:#f8fafc;border:1px solid #e2e8f0;border-radius:10px;\">");
                for (String line : lines) {
                    int colon = line.indexOf(':');
                    String label = HtmlUtils.htmlEscape(line.substring(0, colon).trim());
                    String value = linkifyEscaped(HtmlUtils.htmlEscape(line.substring(colon + 1).trim()), primaryColor);
                    out.append("<tr><td style=\"padding:10px 14px;border-bottom:1px solid #e2e8f0;font-size:13px;color:#64748b;width:38%;font-weight:600;\">")
                        .append(label)
                        .append("</td><td style=\"padding:10px 14px;border-bottom:1px solid #e2e8f0;font-size:13px;color:#0f172a;font-weight:600;\">")
                        .append(value)
                        .append("</td></tr>");
                }
                out.append("</table>");
            } else {
                String escaped = HtmlUtils.htmlEscape(block).replace("\n", "<br />");
                out.append("<p style=\"margin:0 0 16px;\">")
                    .append(linkifyEscaped(escaped, primaryColor))
                    .append("</p>");
            }
        }

        if (!extractedCodes.isEmpty()) {
            String code = HtmlUtils.htmlEscape(extractedCodes.getFirst());
            out.append("""
                <div style="margin:18px 0;padding:18px 20px;background-color:#f8fafc;border:1px dashed #cbd5e1;border-radius:12px;text-align:center;">
                  <div style="font-size:11px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;color:#64748b;margin-bottom:6px;">Verification Code</div>
                  <div style="font-family:'Courier New',Courier,monospace;font-size:28px;font-weight:700;letter-spacing:6px;color:%s;">%s</div>
                </div>
                """.formatted(primaryColor, code));
        }

        if (!extractedUrls.isEmpty()) {
            String url = extractedUrls.getFirst();
            String safeUrl = HtmlUtils.htmlEscape(url);
            String ctaLabel = ctaLabelForUrl(url);
            out.append("""
                <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:20px 0 8px;">
                  <tr>
                    <td align="center" bgcolor="%s" style="border-radius:8px;">
                      <a href="%s" target="_blank" style="display:inline-block;padding:12px 24px;font-size:14px;font-weight:700;color:#ffffff;text-decoration:none;border-radius:8px;">%s</a>
                    </td>
                  </tr>
                </table>
                """.formatted(primaryColor, safeUrl, ctaLabel));
        }

        return out.toString();
    }

    private boolean allKeyValues(String[] lines) {
        for (String line : lines) {
            int colon = line.indexOf(':');
            if (colon <= 0 || colon >= 40 || line.startsWith("http")) {
                return false;
            }
        }
        return true;
    }

    private String linkifyEscaped(String escapedHtml, String primaryColor) {
        return URL_PATTERN.matcher(escapedHtml)
            .replaceAll("<a href=\"$1\" target=\"_blank\" style=\"color:" + primaryColor + ";text-decoration:underline;word-break:break-all;\">$1</a>");
    }

    private String ctaLabelForUrl(String url) {
        String lower = url.toLowerCase();
        if (lower.contains("/activate")) return "Activate Account";
        if (lower.contains("/reset-password")) return "Reset Password";
        if (lower.contains("/verify")) return "Verify Document";
        if (lower.contains("/applicant-portal")) return "Open Applicant Portal";
        return "Open TIMS Portal";
    }

    private Institution currentInstitution() {
        if (institutions == null) return null;
        try {
            UUID instId = TenantContext.currentInstitutionId().orElse(null);
            return instId == null ? null : institutions.findById(instId).orElse(null);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String buildContactLine(Institution inst) {
        if (inst == null) return "";
        List<String> parts = new ArrayList<>();
        if (inst.getEmail() != null && !inst.getEmail().isBlank()) parts.add(inst.getEmail().trim());
        if (inst.getPhone() != null && !inst.getPhone().isBlank()) parts.add(inst.getPhone().trim());
        if (inst.getAddress() != null && !inst.getAddress().isBlank()) parts.add(inst.getAddress().trim());
        else if (inst.getLocation() != null && !inst.getLocation().isBlank()) parts.add(inst.getLocation().trim());
        return String.join(" · ", parts);
    }

    private String sanitizeHex(String candidate, String fallback) {
        if (candidate != null && candidate.matches("^#[0-9A-Fa-f]{6}$")) {
            return candidate;
        }
        return fallback;
    }
}
