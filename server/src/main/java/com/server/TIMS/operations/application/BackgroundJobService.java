package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.operations.domain.BackgroundJobExecution;
import com.server.TIMS.operations.domain.BackgroundJobStatus;
import com.server.TIMS.operations.repository.BackgroundJobExecutionRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;

@Service
public class BackgroundJobService {
    private final BackgroundJobExecutionRepository jobs;
    private final AuditService audit;

    public BackgroundJobService(BackgroundJobExecutionRepository jobs, AuditService audit) {
        this.jobs = jobs;
        this.audit = audit;
    }

    @Transactional
    public Response create(String jobType, String referenceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        BackgroundJobExecution job = new BackgroundJobExecution(jobType, referenceId);
        job.assignInstitutionId(institutionId);
        jobs.save(job);
        return response(job);
    }

    @Transactional
    public Response start(UUID jobId) {
        BackgroundJobExecution job = forUpdate(jobId);
        if (job.getStatus() != BackgroundJobStatus.QUEUED) {
            throw new IllegalArgumentException("Only queued jobs can be started");
        }
        job.start(Instant.now());
        jobs.save(job);
        return response(job);
    }

    @Transactional
    public Response succeed(UUID jobId, String log) {
        BackgroundJobExecution job = forUpdate(jobId);
        job.succeed(Instant.now(), log);
        jobs.save(job);
        return response(job);
    }

    @Transactional
    public Response fail(UUID jobId, String error, boolean retryable) {
        BackgroundJobExecution job = forUpdate(jobId);
        job.fail(Instant.now(), error, retryable);
        jobs.save(job);
        return response(job);
    }

    @Transactional
    public Response cancel(UUID jobId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        BackgroundJobExecution job = forUpdate(jobId);
        if (job.getStatus() == BackgroundJobStatus.SUCCEEDED
            || job.getStatus() == BackgroundJobStatus.CANCELLED
            || job.getStatus() == BackgroundJobStatus.DEAD_LETTER) {
            throw new IllegalArgumentException("The job cannot be cancelled in its current state");
        }
        job.cancel(Instant.now(), "Cancelled by " + actorId);
        jobs.save(job);
        audit.record(actorId, "BACKGROUND_JOB_CANCELLED", "BACKGROUND_JOB", jobId.toString(),
            "Background job cancelled");
        return response(job);
    }

    @Transactional
    public Response retry(UUID jobId) {
        UUID actorId = actorId();
        BackgroundJobExecution job = forUpdate(jobId);
        if (job.getStatus() != BackgroundJobStatus.FAILED
            && job.getStatus() != BackgroundJobStatus.DEAD_LETTER
            && job.getStatus() != BackgroundJobStatus.CANCELLED) {
            throw new IllegalArgumentException("The job is not in a retryable state");
        }
        job.resetForRetry(Instant.now());
        jobs.save(job);
        audit.record(actorId, "BACKGROUND_JOB_RETRIED", "BACKGROUND_JOB", jobId.toString(),
            "Background job queued for retry");
        return response(job);
    }

    @Transactional(readOnly = true)
    public List<Response> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jobs.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public Metrics metrics() {
        UUID institutionId = TenantContext.requireInstitutionId();
        long queued = jobs.countByInstitutionIdAndStatus(institutionId, BackgroundJobStatus.QUEUED);
        long running = jobs.countByInstitutionIdAndStatus(institutionId, BackgroundJobStatus.RUNNING);
        long failed = jobs.countByInstitutionIdAndStatus(institutionId, BackgroundJobStatus.FAILED);
        long deadLetter = jobs.countByInstitutionIdAndStatus(institutionId, BackgroundJobStatus.DEAD_LETTER);
        long succeeded = jobs.countByInstitutionIdAndStatus(institutionId, BackgroundJobStatus.SUCCEEDED);
        return new Metrics(queued, running, failed, deadLetter, succeeded);
    }

    @Transactional
    public int claimDueForWorker() {
        UUID institutionId = TenantContext.requireInstitutionId();
        var due = jobs.claimDue(institutionId, Instant.now(), PageRequest.of(0, 50));
        for (BackgroundJobExecution job : due) {
            job.start(Instant.now());
            jobs.save(job);
        }
        return due.size();
    }

    private BackgroundJobExecution forUpdate(UUID jobId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return jobs.findByIdAndInstitutionIdForUpdate(jobId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Background job not found"));
    }

    private Response response(BackgroundJobExecution job) {
        return new Response(job.getId(), job.getJobType(), job.getReferenceId(), job.getStatus(),
            job.getAttemptCount(), job.getMaxAttempts(), job.getCreatedAt(), job.getStartedAt(),
            job.getCompletedAt(), job.getNextRetryAt(), job.getLastError(), job.getLogs());
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails details) return details.getUserId();
        throw new IllegalStateException("Authenticated account is required");
    }

    public record Response(UUID id, String jobType, String referenceId, BackgroundJobStatus status,
                           int attemptCount, int maxAttempts, Instant createdAt, Instant startedAt,
                           Instant completedAt, Instant nextRetryAt, String lastError, String logs) {}
    public record Metrics(long queued, long running, long failed, long deadLetter, long succeeded) {}
}
