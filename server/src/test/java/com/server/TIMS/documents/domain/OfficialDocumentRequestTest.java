package com.server.TIMS.documents.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OfficialDocumentRequestTest {
    @Test
    void issuingARequestRecordsTheIssuedDocumentAndDecision() {
        UUID actorId = UUID.randomUUID();
        UUID issuedDocumentId = UUID.randomUUID();
        OfficialDocumentRequest request = new OfficialDocumentRequest(
            UUID.randomUUID(), UUID.randomUUID(), null, UUID.randomUUID());

        request.issue(issuedDocumentId, actorId, "Ready for collection");

        assertThat(request.getStatus()).isEqualTo(DocumentRequestStatus.ISSUED);
        assertThat(request.getIssuedDocumentId()).isEqualTo(issuedDocumentId);
        assertThat(request.getDecidedBy()).isEqualTo(actorId);
        assertThat(request.getDecisionNote()).isEqualTo("Ready for collection");
        assertThat(request.getDecidedAt()).isNotNull();
    }

    @Test
    void decliningRequiresAReasonAndRequestsCannotBeDecidedTwice() {
        OfficialDocumentRequest request = new OfficialDocumentRequest(
            UUID.randomUUID(), UUID.randomUUID(), null, UUID.randomUUID());

        assertThatThrownBy(() -> request.decline(UUID.randomUUID(), " "))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A reason is required to decline a document request");
        assertThat(request.getStatus()).isEqualTo(DocumentRequestStatus.PENDING);

        request.decline(UUID.randomUUID(), "Incomplete supporting records");
        assertThat(request.getStatus()).isEqualTo(DocumentRequestStatus.DECLINED);
        assertThatThrownBy(() -> request.decline(UUID.randomUUID(), "Duplicate decision"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Only pending document requests can be decided");
    }
}
