package com.server.TIMS.operations.application;

import com.server.TIMS.audit.repository.AuditEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RetentionDataLifecycleTest {
    @Test
    void notificationRetentionTargetsOnlyOldTerminalTenantDeliveries() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        RetentionDataLifecycle lifecycle = new RetentionDataLifecycle(jdbc);
        UUID institutionId = UUID.randomUUID();
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(), any())).thenReturn(3L);

        long count = lifecycle.countCandidates(RetentionDataLifecycle.NOTIFICATION_DELIVERIES,
            institutionId, Instant.now(), mock(AuditEventRepository.class));

        assertThat(count).isEqualTo(3L);
        var sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForObject(sql.capture(), eq(Long.class), eq(institutionId.toString()), any());
        assertThat(sql.getValue()).contains("institution_id = ?")
            .contains("created_at < ?")
            .contains("'SENT', 'DELIVERED', 'DEAD_LETTER'");
    }

    @Test
    void refusesUnregisteredRetentionScopes() {
        RetentionDataLifecycle lifecycle = new RetentionDataLifecycle(mock(JdbcTemplate.class));
        assertThatThrownBy(() -> lifecycle.requireSupportedResourceType("STUDENTS"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported retention resource type");
    }
}
