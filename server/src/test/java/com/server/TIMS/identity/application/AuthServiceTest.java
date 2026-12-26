package com.server.TIMS.identity.application;

import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.JwtService;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    @Test
    void loginIssuesBearerTokenForAuthenticatedUser() {
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        JwtService jwtService = mock(JwtService.class);
        AuditService auditService = mock(AuditService.class);
        AccountSecurityService accountSecurityService = mock(AccountSecurityService.class);
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        UUID userId = UUID.randomUUID();
        UserAccount user = mock(UserAccount.class);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("admin@example.com");
        when(user.getInstitutionId()).thenReturn(institutionId);
        when(users.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(user));
        when(jwtService.issue(org.mockito.ArgumentMatchers.eq(userId),
            org.mockito.ArgumentMatchers.eq("admin@example.com"),
            org.mockito.ArgumentMatchers.nullable(UUID.class))).thenReturn("token");
        UserSessionRepository sessions = mock(UserSessionRepository.class);
        when(sessions.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AuthService service = new AuthService(authenticationManager, users, jwtService, auditService,
            accountSecurityService, sessions, java.time.Duration.ofMinutes(15), java.time.Duration.ofDays(30));
        com.server.TIMS.identity.api.AuthDtos.LoginResponse response;
        try {
            response = service.login(new com.server.TIMS.identity.api.AuthDtos.LoginRequest("admin@example.com", "password"));
        } finally {
            TenantContext.clear();
        }

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(900);
        org.mockito.Mockito.verify(authenticationManager).authenticate(any());
    }

    @Test
    void rejectsLoginWhenSelectedInstitutionDoesNotOwnTheAccount() {
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        UUID selectedInstitutionId = UUID.randomUUID();
        UUID accountInstitutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(selectedInstitutionId);
        UserAccount user = new UserAccount("admin@example.com", "hash", "System", "Admin", accountInstitutionId);
        when(users.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(user));
        AuthService service = new AuthService(authenticationManager, users, mock(JwtService.class),
            mock(AuditService.class), mock(AccountSecurityService.class), mock(UserSessionRepository.class),
            java.time.Duration.ofMinutes(15), java.time.Duration.ofDays(30));

        try {
            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                service.login(new com.server.TIMS.identity.api.AuthDtos.LoginRequest("admin@example.com", "password")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid credentials");
        } finally {
            TenantContext.clear();
        }
    }
}
