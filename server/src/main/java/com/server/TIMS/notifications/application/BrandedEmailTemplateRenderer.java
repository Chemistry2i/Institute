package com.server.TIMS.notifications.application;

import com.server.TIMS.institution.domain.Institution;
import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders plain-text notification and authentication messages into responsive,
 * solid-color, inline-CSS HTML emails branded with the active institution's
 * identity and contact details, tailored by message type.
 */
@Component
public class BrandedEmailTemplateRenderer {
    private static final Pattern URL_PATTERN = Pattern.compile("(https?://\\S+)");
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b(\\d{6})\\b");
    private static final DateTimeFormatter ISSUED_DATE_FORMAT =
        DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);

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
        String contactLine = buildContactLine(inst);

        String normalizedSubject = subject == null || subject.isBlank() ? "Notification" : subject.trim();
        String normalizedBody = plainBody == null ? "" : plainBody;
        EmailProfile profile = classifyEmail(normalizedSubject, normalizedBody, shortName, primary);

        String safeSubject = HtmlUtils.htmlEscape(normalizedSubject);
        String bodyHtml = formatBodyBlocks(normalizedBody, primary, profile);
        String issuedDate = ISSUED_DATE_FORMAT.format(LocalDate.now());
        String guidanceHtml = renderGuidanceBox(profile);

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
                    <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="max-width:620px;background-color:#ffffff;border-radius:10px;overflow:hidden;border:1px solid #e2e8f0;">
                      <tr>
                        <td bgcolor="%s" style="background-color:%s;padding:24px 32px;color:#ffffff;">
                          <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0">
                            <tr>
                              <td style="vertical-align:middle;">
                                <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin-bottom:12px;">
                                  <tr>
                                    <td bgcolor="#ffffff" style="background-color:#ffffff;border-radius:4px;padding:3px 9px;font-size:11px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;color:%s;">%s</td>
                                    <td style="padding-left:10px;font-size:11px;font-weight:700;letter-spacing:0.09em;text-transform:uppercase;color:#e2e8f0;">%s</td>
                                  </tr>
                                </table>
                                <h1 style="margin:0 0 6px;font-size:21px;line-height:1.3;font-weight:700;color:#ffffff;">%s</h1>
                                <p style="margin:0;font-size:13px;line-height:1.45;color:#dbeafe;">%s</p>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:12px 32px;background-color:#f8fafc;border-bottom:1px solid #e2e8f0;">
                          <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0">
                            <tr>
                              <td style="font-size:12px;color:#64748b;font-weight:600;">%s</td>
                              <td align="right" style="font-size:12px;color:#64748b;">Issued %s</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:28px 32px 24px;font-size:15px;line-height:1.68;color:#334155;">
                          %s
                          %s
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:18px 32px 24px;background-color:#f8fafc;border-top:1px solid #e2e8f0;font-size:12px;line-height:1.6;color:#64748b;">
                          <p style="margin:0 0 4px;font-weight:700;color:#1e293b;font-size:13px;">%s</p>
                          %s
                          <p style="margin:12px 0 0;padding-top:12px;border-top:1px solid #e2e8f0;font-size:11px;line-height:1.55;color:#94a3b8;">
                            This is an official automated communication sent via the %s portal. Please do not reply directly to this message unless otherwise instructed. If you believe you received this email in error, contact your institution's office immediately. &copy; %d %s. All rights reserved.
                          </p>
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
            primary, primary,
            primary, HtmlUtils.htmlEscape(shortName),
            HtmlUtils.htmlEscape(profile.categoryLabel),
            safeSubject,
            HtmlUtils.htmlEscape(instName),
            HtmlUtils.htmlEscape(profile.officeLabel),
            HtmlUtils.htmlEscape(issuedDate),
            bodyHtml,
            guidanceHtml,
            HtmlUtils.htmlEscape(instName),
            contactLine.isBlank() ? "" : "<p style=\"margin:0;color:#475569;\">" + HtmlUtils.htmlEscape(contactLine) + "</p>",
            HtmlUtils.htmlEscape(shortName),
            Year.now().getValue(),
            HtmlUtils.htmlEscape(shortName)
        );
    }

    private EmailProfile classifyEmail(String subject, String body, String shortName, String primaryColor) {
        String combined = (subject + " " + body).toLowerCase(Locale.ROOT);

        if (combined.contains("verification code") || combined.contains("one-time") || combined.contains("otp")
            || combined.contains("reset password") || combined.contains("password reset")
            || combined.contains("activate account") || combined.contains("verify your")) {
            return new EmailProfile(
                "SECURITY & ACCESS",
                "Information Security & Accounts",
                "Security notice",
                "Never share this verification code or link with anyone. Institutional staff will never ask you for your password or one-time code. If you did not request this action, please ignore this email or report it to IT Support.",
                "#f8fafc",
                primaryColor,
                "#334155"
            );
        }
        if (combined.contains("congratulations") || combined.contains("offer issued") || combined.contains("admission offer")) {
            return new EmailProfile(
                "OFFICIAL ADMISSION OFFER",
                "Office of the Academic Registrar — Admissions",
                "Recommended next steps",
                "Sign in to the Applicant Portal to download your official offer letter, review any conditions attached to your offer, and confirm your acceptance before the stated response deadline.",
                "#f0fdf4",
                "#15803d",
                "#166534"
            );
        }
        if (combined.contains("payment confirmed") || combined.contains("payment receipt")
            || combined.contains("fee verified") || combined.contains("application fee payment confirmed")) {
            return new EmailProfile(
                "PAYMENT RECEIPT",
                "Finance & Bursar's Office",
                "Keep for your records",
                "This message serves as confirmation of your recorded payment. Please retain your payment reference number for future inquiries, fee clearance, or registration verification.",
                "#f0fdf4",
                "#15803d",
                "#166534"
            );
        }
        if (combined.contains("central registration started") || combined.contains("matriculat")
            || combined.contains("welcome!")) {
            return new EmailProfile(
                "WELCOME TO " + shortName.toUpperCase(Locale.ROOT),
                "Academic Registry — Enrolment Services",
                "Getting started",
                "Use your provisional student number in all correspondence with the Registry and Finance offices. Sign in to review your fee invoice, complete identity checks, and finalize registration.",
                "#eff6ff",
                primaryColor,
                "#1e3a8a"
            );
        }
        if (combined.contains("action required") || combined.contains("documents pending")
            || combined.contains("reminder") || combined.contains("deadline") || combined.contains("expired")) {
            return new EmailProfile(
                "ACTION REQUIRED",
                "Office of Admissions",
                "Important reminder",
                "Please review this notice promptly and sign in to your portal to complete any outstanding steps before the deadline to avoid delays in processing your application or enrolment.",
                "#fffbeb",
                "#b45309",
                "#92400e"
            );
        }
        if (combined.contains("withdrawn") || combined.contains("declined")
            || combined.contains("not successful") || combined.contains("unable to offer")
            || combined.contains("rejected")) {
            return new EmailProfile(
                "APPLICATION DECISION",
                "Office of the Academic Registrar — Admissions",
                "Questions or appeals",
                "If you require clarification regarding this decision or wish to submit a formal appeal within the published window, please sign in to your Applicant Portal or contact the Admissions Office.",
                "#f8fafc",
                "#475569",
                "#334155"
            );
        }
        if (combined.contains("appeal") || combined.contains("deferment")) {
            return new EmailProfile(
                "REQUEST UPDATE",
                "Admissions Committee Secretariat",
                "Review process",
                "Formal requests are reviewed by the relevant committee in order of receipt. You will receive another notification and portal update as soon as a determination has been recorded.",
                "#f8fafc",
                primaryColor,
                "#334155"
            );
        }
        if (combined.contains("screening") || combined.contains("waitlisted")
            || combined.contains("approved") || combined.contains("application submitted")
            || combined.contains("submission")) {
            return new EmailProfile(
                "STATUS UPDATE",
                "Office of Admissions",
                "Track your progress",
                "You can monitor real-time screening updates, document verification status, and next-stage requirements at any time through the Applicant Portal using your application reference.",
                "#eff6ff",
                primaryColor,
                "#1e3a8a"
            );
        }
        return new EmailProfile(
            "OFFICIAL NOTICE",
            "Institutional Communications",
            null,
            null,
            "#f8fafc",
            primaryColor,
            "#334155"
        );
    }

    private String renderGuidanceBox(EmailProfile profile) {
        if (profile.calloutTitle == null || profile.calloutBody == null) {
            return "";
        }
        return """
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="margin:22px 0 4px;">
              <tr>
                <td bgcolor="%s" style="background-color:%s;border-left:4px solid %s;border-radius:0 6px 6px 0;padding:14px 16px;">
                  <div style="font-size:12px;font-weight:700;letter-spacing:0.04em;text-transform:uppercase;color:%s;margin-bottom:4px;">%s</div>
                  <div style="font-size:13px;line-height:1.58;color:%s;">%s</div>
                </td>
              </tr>
            </table>
            """.formatted(
            profile.calloutBg,
            profile.calloutBg,
            profile.calloutBorder,
            profile.calloutText,
            HtmlUtils.htmlEscape(profile.calloutTitle),
            profile.calloutText,
            HtmlUtils.htmlEscape(profile.calloutBody)
        );
    }

    private String formatBodyBlocks(String plainBody, String primaryColor, EmailProfile profile) {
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
            if (lines.length > 1 && allKeyValues(lines)) {
                out.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:6px 0 18px;border:1px solid #e2e8f0;border-radius:8px;overflow:hidden;\">");
                for (int i = 0; i < lines.length; i++) {
                    String line = lines[i];
                    int colon = line.indexOf(':');
                    String label = HtmlUtils.htmlEscape(line.substring(0, colon).trim());
                    String value = linkifyEscaped(HtmlUtils.htmlEscape(line.substring(colon + 1).trim()), primaryColor);
                    String rowBg = (i % 2 == 0) ? "#ffffff" : "#f8fafc";
                    String borderBottom = (i == lines.length - 1) ? "none" : "1px solid #e2e8f0";
                    out.append("<tr>")
                        .append("<td bgcolor=\"").append(rowBg).append("\" style=\"background-color:").append(rowBg)
                        .append(";padding:10px 14px;border-bottom:").append(borderBottom)
                        .append(";font-size:13px;color:#64748b;width:38%;font-weight:600;vertical-align:top;\">")
                        .append(label)
                        .append("</td>")
                        .append("<td bgcolor=\"").append(rowBg).append("\" style=\"background-color:").append(rowBg)
                        .append(";padding:10px 14px;border-bottom:").append(borderBottom)
                        .append(";font-size:13px;color:#0f172a;font-weight:600;vertical-align:top;\">")
                        .append(value)
                        .append("</td></tr>");
                }
                out.append("</table>");
            } else if (lines.length > 1 && allBullets(lines)) {
                out.append("<ul style=\"margin:0 0 16px;padding-left:20px;color:#334155;\">");
                for (String line : lines) {
                    String item = line.replaceFirst("^[-*•]\\s+", "").trim();
                    out.append("<li style=\"margin:0 0 6px;\">")
                        .append(linkifyEscaped(HtmlUtils.htmlEscape(item), primaryColor))
                        .append("</li>");
                }
                out.append("</ul>");
            } else {
                String escaped = HtmlUtils.htmlEscape(block).replace("\n", "<br />");
                out.append("<p style=\"margin:0 0 15px;\">")
                    .append(linkifyEscaped(escaped, primaryColor))
                    .append("</p>");
            }
        }

        if (!extractedCodes.isEmpty()) {
            String code = HtmlUtils.htmlEscape(extractedCodes.getFirst());
            out.append("""
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="margin:20px 0 18px;">
                  <tr>
                    <td align="center" bgcolor="#f8fafc" style="background-color:#f8fafc;border:1px solid #cbd5e1;border-radius:8px;padding:18px 20px;">
                      <div style="font-size:11px;font-weight:700;letter-spacing:0.1em;text-transform:uppercase;color:#64748b;margin-bottom:8px;">One-Time Verification Code</div>
                      <div style="font-family:'Courier New',Courier,monospace;font-size:30px;font-weight:700;letter-spacing:8px;color:%s;">%s</div>
                    </td>
                  </tr>
                </table>
                """.formatted(primaryColor, code));
        }

        if (!extractedUrls.isEmpty()) {
            String url = extractedUrls.getFirst();
            String safeUrl = HtmlUtils.htmlEscape(url);
            String ctaLabel = ctaLabelForUrl(url, profile);
            out.append("""
                <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:20px 0 10px;">
                  <tr>
                    <td align="center" bgcolor="%s" style="background-color:%s;border-radius:6px;">
                      <a href="%s" target="_blank" style="display:inline-block;padding:12px 26px;font-size:14px;font-weight:700;color:#ffffff;text-decoration:none;border-radius:6px;">%s</a>
                    </td>
                  </tr>
                </table>
                """.formatted(primaryColor, primaryColor, safeUrl, HtmlUtils.htmlEscape(ctaLabel)));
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

    private boolean allBullets(String[] lines) {
        for (String line : lines) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("- ") && !trimmed.startsWith("* ") && !trimmed.startsWith("• ")) {
                return false;
            }
        }
        return true;
    }

    private String linkifyEscaped(String escapedHtml, String primaryColor) {
        return URL_PATTERN.matcher(escapedHtml)
            .replaceAll("<a href=\"$1\" target=\"_blank\" style=\"color:" + primaryColor + ";text-decoration:underline;word-break:break-all;\">$1</a>");
    }

    private String ctaLabelForUrl(String url, EmailProfile profile) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.contains("/activate")) return "Activate Account";
        if (lower.contains("/reset-password")) return "Reset Password";
        if (lower.contains("/verify")) return "Verify Document";
        if (lower.contains("/applicant-portal")) return "Open Applicant Portal";
        if ("OFFICIAL ADMISSION OFFER".equals(profile.categoryLabel)) return "View Offer Letter";
        if ("PAYMENT RECEIPT".equals(profile.categoryLabel)) return "View Application";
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

    private record EmailProfile(
        String categoryLabel,
        String officeLabel,
        String calloutTitle,
        String calloutBody,
        String calloutBg,
        String calloutBorder,
        String calloutText
    ) {}
}
