package com.server.TIMS.documents.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentTemplateTest {
    @Test
    void publishedTemplateCannotBeEdited() {
        DocumentTemplate template = new DocumentTemplate("STATUS", 1, "Status letter", "STATUS LETTER",
            "Example Institute", null, null, null, "Body", "Registrar", null);
        template.publish();

        assertThatThrownBy(() -> template.updateDraft("Changed", "Changed", "Example Institute",
            null, null, null, "Changed body", "Registrar", null))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Published templates are immutable");
    }
}
