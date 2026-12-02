package com.server.TIMS.student.repository;

import com.server.TIMS.student.domain.StudentDocumentStatus;

import java.time.Instant;
import java.util.UUID;

public interface StudentDocumentQueueProjection {
    UUID getId();
    UUID getStudentId();
    String getStudentNumber();
    String getStudentName();
    String getName();
    String getFileName();
    String getContentType();
    long getFileSize();
    StudentDocumentStatus getStatus();
    UUID getUploadedBy();
    Instant getUploadedAt();
    UUID getReviewedBy();
    Instant getReviewedAt();
    String getReviewNote();
}
