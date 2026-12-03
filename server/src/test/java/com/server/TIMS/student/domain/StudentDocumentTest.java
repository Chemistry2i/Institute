package com.server.TIMS.student.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentDocumentTest {
    @Test
    void verifierCannotReviewTheirOwnUpload() {
        UUID uploaderId = UUID.randomUUID();
        StudentDocument document = document(uploaderId);

        assertThatThrownBy(() -> document.review(StudentDocumentStatus.VERIFIED, uploaderId, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("The document uploader cannot review their own upload");
        assertThat(document.getStatus()).isEqualTo(StudentDocumentStatus.RECEIVED);
    }

    @Test
    void rejectedDocumentRequiresReasonAndCannotBeReviewedTwice() {
        StudentDocument document = document(UUID.randomUUID());
        UUID reviewerId = UUID.randomUUID();

        assertThatThrownBy(() -> document.review(StudentDocumentStatus.REJECTED, reviewerId, "  "))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("A reason is required when rejecting a student document");
        document.review(StudentDocumentStatus.REJECTED, reviewerId, "Unreadable scan");

        assertThat(document.getStatus()).isEqualTo(StudentDocumentStatus.REJECTED);
        assertThat(document.getReviewedBy()).isEqualTo(reviewerId);
        assertThat(document.getReviewNote()).isEqualTo("Unreadable scan");
        assertThatThrownBy(() -> document.review(StudentDocumentStatus.VERIFIED, UUID.randomUUID(), null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Only received student documents can be reviewed");
    }

    private StudentDocument document(UUID uploaderId) {
        return new StudentDocument(UUID.randomUUID(), "Academic transcript", "transcript.pdf",
            UUID.randomUUID() + ".pdf", "https://res.cloudinary.com/test/raw/authenticated/example.pdf",
            "folder/example", "raw", "pdf", 1L, "application/pdf", 100, uploaderId);
    }
}
