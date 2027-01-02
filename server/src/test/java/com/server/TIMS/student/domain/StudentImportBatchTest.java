package com.server.TIMS.student.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StudentImportBatchTest {
    @Test
    void previewCountsRejectedAndValidRows() {
        StudentImportBatch batch = new StudentImportBatch("import-key", "abc", "students.csv",
            UUID.randomUUID(), 3);

        batch.markPreviewed(2, 1);

        assertThat(batch.getStatus()).isEqualTo(StudentImportStatus.PREVIEWED);
        assertThat(batch.getValidRows()).isEqualTo(2);
        assertThat(batch.getRejectedRows()).isEqualTo(1);
    }

    @Test
    void partialCommitKeepsFailedRowsRecoverable() {
        StudentImportBatch batch = new StudentImportBatch("import-key", "abc", "students.csv",
            UUID.randomUUID(), 3);
        batch.markPreviewed(3, 0);

        batch.setCounts(3, 2, 0, 0, 1);

        assertThat(batch.getStatus()).isEqualTo(StudentImportStatus.FAILED);
        assertThat(batch.getCreatedRows()).isEqualTo(2);
        assertThat(batch.getFailedRows()).isEqualTo(1);
    }
}
