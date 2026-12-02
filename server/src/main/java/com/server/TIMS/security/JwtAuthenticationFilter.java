package com.server.TIMS.security;

import com.server.TIMS.institution.repository.InstitutionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    public JwtAuthenticationFilter(JwtService jwtService, UserAccountDetailsService userDetailsService, InstitutionRepository institutions) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.institutions = institutions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        try {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
                try {
                    String token = header.substring(7);
                    var userId = jwtService.userId(token);
                    var userDetails = userDetailsService.loadById(userId);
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
}
