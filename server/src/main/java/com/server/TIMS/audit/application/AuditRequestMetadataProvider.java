package com.server.TIMS.audit.application;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class AuditRequestMetadataProvider {
    private static final Pattern MOBILE = Pattern.compile("(?i)iphone|ipod|mobile");
    private static final Pattern ANDROID = Pattern.compile("(?i)android");
    private static final Pattern ANDROID_MOBILE = Pattern.compile("(?i)android.*mobile");
    private static final Pattern TABLET = Pattern.compile("(?i)ipad|tablet");
    private final AuditLocationResolver locations;

    public AuditRequestMetadataProvider(AuditLocationResolver locations) {
        this.locations = locations;
    }

    public Metadata capture() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return Metadata.empty();
        }
        HttpServletRequest request = attributes.getRequest();
        String ip = request.getRemoteAddr();
        if (ip != null && ip.length() > 64) ip = ip.substring(0, 64);
        String userAgent = request.getHeader("User-Agent");
        return new Metadata(ip, classifyDevice(userAgent), classifyBrowser(userAgent),
            classifyOperatingSystem(userAgent), locations.resolve(ip));
    }

    private String classifyDevice(String userAgent) {
        if (userAgent == null) return "Unknown";
        if (TABLET.matcher(userAgent).find()) return "Tablet";
        if (ANDROID.matcher(userAgent).find() && !ANDROID_MOBILE.matcher(userAgent).find()) return "Tablet";
        if (MOBILE.matcher(userAgent).find()) return "Mobile";
        return "Desktop";
    }

    private String classifyBrowser(String userAgent) {
        if (userAgent == null) return "Unknown";
        String value = userAgent.toLowerCase(Locale.ROOT);
        if (value.contains("edg/")) return "Edge";
        if (value.contains("opr/") || value.contains("opera")) return "Opera";
        if (value.contains("firefox/") || value.contains("fxios/")) return "Firefox";
        if (value.contains("chrome/") || value.contains("chromium/") || value.contains("crios/")) return "Chrome";
        if (value.contains("safari/")) return "Safari";
        return "Other";
    }

    private String classifyOperatingSystem(String userAgent) {
        if (userAgent == null) return "Unknown";
        String value = userAgent.toLowerCase(Locale.ROOT);
        if (value.contains("windows")) return "Windows";
        if (value.contains("android")) return "Android";
        if (value.contains("iphone") || value.contains("ipad") || value.contains("ios")) return "iOS";
        if (value.contains("mac os") || value.contains("macintosh")) return "macOS";
        if (value.contains("linux")) return "Linux";
        return "Other";
    }

    public record Metadata(String clientIp, String deviceType, String browser,
                           String operatingSystem, String location) {
        public static Metadata empty() {
            return new Metadata(null, null, null, null, null);
        }
    }
}
