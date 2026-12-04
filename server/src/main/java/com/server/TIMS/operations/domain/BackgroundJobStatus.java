package com.server.TIMS.operations.domain;

public enum BackgroundJobStatus {
    QUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    DEAD_LETTER
}
