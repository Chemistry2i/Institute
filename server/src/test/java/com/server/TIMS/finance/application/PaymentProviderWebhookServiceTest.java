package com.server.TIMS.finance.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.admissions.application.AdmissionsService;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.repository.PaymentProviderEventRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class PaymentProviderWebhookServiceTest {
    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void routesSignedApplicationFeePaymentsToAdmissions() throws Exception {
        UUID institutionId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        PaymentProviderEventRepository events = mock(PaymentProviderEventRepository.class);
        when(events.findByInstitutionIdAndProviderAndProviderEventId(
            institutionId, "provider", "event-1")).thenReturn(Optional.empty());
        PaymentProviderConfiguration configuration = new PaymentProviderConfiguration();
        configuration.setDefaultSecret("test-webhook-secret");
        AdmissionsService admissions = mock(AdmissionsService.class);
        FinanceService finance = mock(FinanceService.class);
        PaymentProviderWebhookService service = new PaymentProviderWebhookService(
            events, configuration, finance, admissions, new ObjectMapper(), mock(AuditService.class));

        byte[] body = ("""
            {"eventId":"event-1","paymentReference":"app-fee-1","applicationId":"%s",
             "status":"SUCCESS","amount":25000.00,"currency":"ugx"}
            """).formatted(applicationId).getBytes(StandardCharsets.UTF_8);

        var response = service.process("Provider", signature("test-webhook-secret", body), body);

        assertThat(response.status()).isEqualTo("PROCESSED");
        verify(admissions).verifyApplicationFeeFromProvider(
            applicationId, "app-fee-1", new java.math.BigDecimal("25000.00"), "UGX", "provider");
        verifyNoInteractions(finance);
    }

    @Test
    void rejectsProviderAmountsWithMoreThanTwoDecimalPlaces() throws Exception {
        UUID institutionId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        PaymentProviderEventRepository events = mock(PaymentProviderEventRepository.class);
        when(events.findByInstitutionIdAndProviderAndProviderEventId(
            institutionId, "provider", "event-2")).thenReturn(Optional.empty());
        PaymentProviderConfiguration configuration = new PaymentProviderConfiguration();
        configuration.setDefaultSecret("test-webhook-secret");
        AdmissionsService admissions = mock(AdmissionsService.class);
        PaymentProviderWebhookService service = new PaymentProviderWebhookService(
            events, configuration, mock(FinanceService.class), admissions, new ObjectMapper(),
            mock(AuditService.class));

        byte[] body = ("""
            {"eventId":"event-2","paymentReference":"app-fee-2","applicationId":"%s",
             "status":"SUCCESS","amount":25000.001,"currency":"UGX"}
            """).formatted(applicationId).getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> service.process("Provider", signature("test-webhook-secret", body), body))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Payment amount must not have more than two decimal places");
        verifyNoInteractions(admissions);
    }

    private static String signature(String secret, byte[] body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body));
    }
}
