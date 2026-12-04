package com.server.TIMS.documents.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentTemplateTest {
    @Test
    void publishedTemplateCannotBeEdited() {
        DocumentTemplate template = new DocumentTemplate("STATUS", 1, "Status letter", "STATUS LETTER",
            "Example Institute", null, null, null, "Body", "Registrar", null);
        template.submitForApproval(UUID.randomUUID());
        template.approve(UUID.randomUUID(), null);

        assertThatThrownBy(() -> template.updateDraft("Changed", "Changed", "Example Institute",
            null, null, null, "Changed body", "Registrar", null, null))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Only draft templates can be edited");
    }

    @Test
    void submitterCannotApproveTheirOwnTemplate() {
        UUID actorId = UUID.randomUUID();
        DocumentTemplate template = new DocumentTemplate("STATUS", 1, "Status letter", "STATUS LETTER",
            "Example Institute", null, null, null, "Body", "Registrar", null);
        template.submitForApproval(actorId);

        assertThatThrownBy(() -> template.approve(actorId, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("The template submitter cannot approve their own template");
    }
}
