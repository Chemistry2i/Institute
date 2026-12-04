package com.server.TIMS.operations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "background_job_executions")
public class BackgroundJobExecution extends InstitutionScopedEntity {
    @Column(nullable = false, length = 100)
    private String jobType;

    @Column(length = 36)
    private String referenceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackgroundJobStatus status = BackgroundJobStatus.QUEUED;

    @Column(nullable = false)
    private int attemptCount;

    @Column(nullable = false)
    private int maxAttempts = 3;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column
    private Instant startedAt;

    @Column
    private Instant completedAt;

    @Column
    private Instant nextRetryAt;

    @Column(length = 4000)
    private String lastError;

    @Column(length = 4000)
    private String logs;

    protected BackgroundJobExecution() {}

    public BackgroundJobExecution(String jobType, String referenceId) {
        this.jobType = jobType;
        this.referenceId = referenceId;
    }

    public String getJobType() { return jobType; }
    public String getReferenceId() { return referenceId; }
    public BackgroundJobStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public int getMaxAttempts() { return maxAttempts; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getNextRetryAt() { return nextRetryAt; }
    public String getLastError() { return lastError; }
    public String getLogs() { return logs; }

    public void start(Instant now) {
        status = BackgroundJobStatus.RUNNING;
        attemptCount++;
        startedAt = now;
        completedAt = null;
        nextRetryAt = null;
        lastError = null;
        appendLog(now, "Job started");
    }

    public void succeed(Instant now, String log) {
        status = BackgroundJobStatus.SUCCEEDED;
        completedAt = now;
        nextRetryAt = null;
        appendLog(now, log);
    }

    public void fail(Instant now, String error, boolean retryable) {
        lastError = error;
        completedAt = now;
        if (retryable && attemptCount < maxAttempts) {
            status = BackgroundJobStatus.FAILED;
            long delaySeconds = 30L * (1L << Math.min(attemptCount - 1, 5));
            nextRetryAt = now.plusSeconds(delaySeconds);
        } else {
            status = BackgroundJobStatus.DEAD_LETTER;
            nextRetryAt = null;
        }
        appendLog(now, "Job failed: " + error);
    }

    public void cancel(Instant now, String reason) {
        status = BackgroundJobStatus.CANCELLED;
        completedAt = now;
        nextRetryAt = null;
        appendLog(now, "Job cancelled: " + reason);
    }

    public void resetForRetry(Instant now) {
        status = BackgroundJobStatus.QUEUED;
        startedAt = null;
        completedAt = null;
        nextRetryAt = now;
        lastError = null;
        appendLog(now, "Job manually queued for retry");
    }

    private void appendLog(Instant now, String line) {
        String entry = now + " " + line;
        logs = logs == null || logs.isBlank() ? entry : logs + "\n" + entry;
        if (logs.length() > 4000) logs = logs.substring(logs.length() - 4000);
    }
}
