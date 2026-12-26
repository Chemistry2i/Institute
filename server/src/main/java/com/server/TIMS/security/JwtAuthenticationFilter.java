package com.server.TIMS.security;

import com.server.TIMS.institution.repository.InstitutionRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Cookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserAccountDetailsService userDetailsService;
    private final InstitutionRepository institutions;
    private final UserSessionRepository sessions;

    public JwtAuthenticationFilter(JwtService jwtService, UserAccountDetailsService userDetailsService,
                                   InstitutionRepository institutions, UserSessionRepository sessions) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.institutions = institutions;
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : cookieToken(request);
            if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                try {
                    var userId = jwtService.userId(token);
                    var userDetails = userDetailsService.loadById(userId);
                    var sessionId = jwtService.sessionId(token);
                    if (sessionId != null && (!(userDetails instanceof TenantUserDetails tenantUser)
                        || !sessions.existsByIdAndInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
                            sessionId, tenantUser.getInstitutionId(), userId, java.time.Instant.now()))) {
                        throw new IllegalArgumentException("Session is no longer active");
                    }
                    var authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    if (userDetails instanceof TenantUserDetails tenantUser && tenantUser.getInstitutionId() != null) {
                        TenantContext.setInstitutionId(tenantUser.getInstitutionId());
                    }
                } catch (RuntimeException ignored) {
                    SecurityContextHolder.clearContext();
                }
            }
            if (SecurityContextHolder.getContext().getAuthentication() == null
                && TenantContext.currentInstitutionId().isEmpty()) {
                String institutionCode = request.getHeader("X-Institution-Code");
                if (institutionCode != null && !institutionCode.isBlank()) {
                    institutions.findByCodeIgnoreCaseAndActiveTrue(institutionCode.trim())
                        .ifPresent(institution -> TenantContext.setInstitutionId(institution.getId()));
                }
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private String cookieToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if ("TIMS_ACCESS_TOKEN".equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }
}
