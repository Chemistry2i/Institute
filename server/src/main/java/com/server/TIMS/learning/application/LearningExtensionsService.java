package com.server.TIMS.learning.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.domain.AssessmentComponent;
import com.server.TIMS.examinations.domain.AssessmentMark;
import com.server.TIMS.examinations.domain.AssessmentStatus;
import com.server.TIMS.examinations.domain.MarkStatus;
import com.server.TIMS.examinations.repository.AssessmentComponentRepository;
import com.server.TIMS.examinations.repository.AssessmentMarkRepository;
import com.server.TIMS.learning.api.LearningExtensionsDtos;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import io.jsonwebtoken.Jwts;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class LearningExtensionsService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final CourseOfferingRepository offerings;
    private final CourseRegistrationRepository registrations;
    private final CurrentStudentProvider currentStudent;
    private final AssessmentComponentRepository components;
    private final AssessmentMarkRepository marks;
    private final AuditService audit;

    @Value("${tims.learning.plagiarism.webhook-secret:}")
    private String plagiarismWebhookSecret;

    @Value("${tims.learning.integration.webhook-secret:}")
    private String integrationWebhookSecret;

    @Value("${tims.learning.lti.platform-issuer:}")
    private String ltiPlatformIssuer;

    @Value("${tims.learning.lti.signing-key:}")
    private String ltiSigningKeyEncoded;

    @Value("${tims.learning.lti.key-id:}")
    private String ltiKeyId;

    @Value("${tims.learning.scorm.session-minutes:120}")
    private int scormSessionMinutes;

    public LearningExtensionsService(JdbcTemplate jdbc, ObjectMapper objectMapper,
                                     CourseOfferingRepository offerings,
                                     CourseRegistrationRepository registrations,
                                     CurrentStudentProvider currentStudent,
                                     AssessmentComponentRepository components,
                                     AssessmentMarkRepository marks, AuditService audit) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.offerings = offerings;
        this.registrations = registrations;
        this.currentStudent = currentStudent;
        this.components = components;
        this.marks = marks;
        this.audit = audit;
    }

    @Transactional
    public Map<String, Object> exchangeVideoLaunchTicket(UUID tenant, String ticket) {
        if (ticket == null || ticket.length() < 32 || ticket.length() > 128) {
            throw new AccessDeniedException("Invalid or expired video launch ticket");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("""
            select integration_id, student_id, expires_at
            from learning_integration_launch_tickets
            where institution_id = ? and token_hash = ? and consumed_at is null
              and expires_at > current_timestamp
            for update
            """, id(tenant), sha256(ticket));
        if (rows.isEmpty()) throw new AccessDeniedException("Invalid or expired video launch ticket");
        Map<String, Object> row = rows.getFirst();
        UUID integrationId = uuid(row.get("integration_id"));
        UUID studentId = uuid(row.get("student_id"));
        int consumed = jdbc.update("""
            update learning_integration_launch_tickets set consumed_at = current_timestamp
            where institution_id = ? and token_hash = ? and consumed_at is null
              and expires_at > current_timestamp
            """, id(tenant), sha256(ticket));
        if (consumed != 1) throw new AccessDeniedException("Video launch ticket has already been consumed");
        UUID offeringId = integrationOfferingForType(tenant, integrationId, "VIDEO");
        requireRegistered(studentId, offeringId, tenant);
        return Map.of("integrationId", integrationId, "studentId", studentId,
            "offeringId", offeringId, "expiresAt", instant(row.get("expires_at")));
    }

    @Transactional
    public UUID createQuiz(LearningExtensionsDtos.QuizRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        CourseOffering offering = editableOffering(request.offeringId(), tenant, actor);
        if (!offering.isActive()) throw new IllegalArgumentException("Quiz requires an active course offering");
        if (!request.closesAt().isAfter(request.opensAt())) throw new IllegalArgumentException("Quiz closing time must follow opening time");
        BigDecimal maximum = request.questions().stream().map(LearningExtensionsDtos.QuestionRequest::points)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        UUID quizId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_quizzes
              (id, institution_id, offering_id, title, instructions, opens_at, closes_at,
               time_limit_minutes, maximum_attempts, published, created_by)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, id(quizId), id(tenant), id(offering.getId()), request.title().trim(),
            clean(request.instructions()), request.opensAt(), request.closesAt(),
            request.timeLimitMinutes(), request.maximumAttempts(), request.published(), id(actor));
        int position = 1;
        for (LearningExtensionsDtos.QuestionRequest question : request.questions()) {
            String type = question.questionType().toUpperCase(Locale.ROOT);
            List<String> options = question.options().stream().map(String::trim).toList();
            if (!options.contains(question.correctAnswer().trim())) {
                throw new IllegalArgumentException("Question answer must match one of its options");
            }
            if (type.equals("TRUE_FALSE") && (options.size() != 2
                || !options.contains("True") || !options.contains("False"))) {
                throw new IllegalArgumentException("True/false questions require the options True and False");
            }
            jdbc.update("""
                insert into learning_quiz_questions
                  (id, institution_id, quiz_id, position_no, prompt, options_text, correct_answer, points)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(quizId), position++, question.prompt().trim(),
                json(options), question.correctAnswer().trim(), question.points());
        }
        audit.record(actor, "CREATE", "LEARNING_QUIZ", quizId.toString(),
            "Published quiz configuration saved; maximum score " + maximum);
        return quizId;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> quizzesForStudent() {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<UUID> offeringIds = registrations.findByInstitutionIdAndStudentIdAndStatus(
                tenant, student.getId(), RegistrationStatus.REGISTERED).stream()
            .map(row -> row.getOfferingId()).filter(java.util.Objects::nonNull).distinct().toList();
        if (offeringIds.isEmpty()) return List.of();
        String placeholders = String.join(",", java.util.Collections.nCopies(offeringIds.size(), "?"));
        List<Object> args = new ArrayList<>();
        args.add(id(tenant));
        args.addAll(offeringIds.stream().map(LearningExtensionsService::id).toList());
        args.add(Instant.now());
        return jdbc.queryForList("""
            select id, offering_id, title, instructions, opens_at, closes_at,
                   time_limit_minutes, maximum_attempts
            from learning_quizzes
            where institution_id = ? and offering_id in (%s) and published = true
              and closes_at > ?
            order by opens_at
            """.formatted(placeholders), args.toArray());
    }

    @Transactional(readOnly = true)
    public LearningExtensionsDtos.StudentQuizResponse studentQuiz(UUID quizId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        Map<String, Object> quiz = jdbc.queryForMap("""
            select id, offering_id, title, instructions, opens_at, closes_at,
                   time_limit_minutes, maximum_attempts, published
            from learning_quizzes where id = ? and institution_id = ?
            """, id(quizId), id(tenant));
        if (!Boolean.TRUE.equals(quiz.get("published"))) {
            throw new IllegalArgumentException("Quiz is not published");
        }
        requireRegistered(student.getId(), uuid(quiz.get("offering_id")), tenant);
        Instant now = Instant.now();
        Instant opensAt = instant(quiz.get("opens_at"));
        Instant closesAt = instant(quiz.get("closes_at"));
        if (now.isBefore(opensAt) || !now.isBefore(closesAt)) {
            throw new IllegalArgumentException("Quiz questions are available only during the quiz window");
        }
        List<Map<String, Object>> questions = jdbc.queryForList("""
            select id, position_no, prompt, options_text, points
            from learning_quiz_questions where institution_id = ? and quiz_id = ?
            order by position_no
            """, id(tenant), id(quizId)).stream().map(row -> {
            try {
                row.put("options", objectMapper.readValue(String.valueOf(row.remove("options_text")),
                    new TypeReference<List<String>>() {}));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Stored quiz options are invalid", e);
            }
            return row;
        }).toList();
        Integer attemptsUsed = jdbc.queryForObject("""
            select count(*) from learning_quiz_attempts
            where institution_id = ? and quiz_id = ? and student_id = ?
            """, Integer.class, id(tenant), id(quizId), id(student.getId()));
        int maxAttempts = ((Number) quiz.get("maximum_attempts")).intValue();
        int attemptsRemaining = Math.max(0, maxAttempts - (attemptsUsed == null ? 0 : attemptsUsed));
        if (attemptsRemaining == 0) throw new IllegalArgumentException("Quiz attempt limit reached");
        return new LearningExtensionsDtos.StudentQuizResponse(quizId, String.valueOf(quiz.get("title")),
            String.valueOf(quiz.get("instructions")), opensAt, closesAt,
            ((Number) quiz.get("time_limit_minutes")).intValue(), attemptsRemaining, questions);
    }

    @Transactional
    public LearningExtensionsDtos.QuizAttemptResponse startQuiz(UUID quizId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        Map<String, Object> quiz = jdbc.queryForMap("""
            select id, offering_id, opens_at, closes_at, time_limit_minutes, maximum_attempts
            from learning_quizzes
            where id = ? and institution_id = ? and published = true
            for update
            """, id(quizId), id(tenant));
        UUID offeringId = uuid(quiz.get("offering_id"));
        requireRegistered(student.getId(), offeringId, tenant);
        Instant now = Instant.now();
        Instant opensAt = instant(quiz.get("opens_at"));
        Instant closesAt = instant(quiz.get("closes_at"));
        if (now.isBefore(opensAt) || !now.isBefore(closesAt)) {
            throw new IllegalArgumentException("Quiz is outside its availability window");
        }
        Integer maximumAttempts = ((Number) quiz.get("maximum_attempts")).intValue();
        Integer attemptNumber = jdbc.queryForObject("""
            select count(*) from learning_quiz_attempts
            where institution_id = ? and quiz_id = ? and student_id = ?
            """, Integer.class, id(tenant), id(quizId), id(student.getId()));
        int nextAttempt = (attemptNumber == null ? 0 : attemptNumber) + 1;
        if (nextAttempt > maximumAttempts) throw new IllegalArgumentException("Quiz attempt limit reached");
        UUID attemptId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_quiz_attempts
              (id, institution_id, quiz_id, student_id, attempt_number, started_at, status)
            values (?, ?, ?, ?, ?, ?, 'IN_PROGRESS')
            """, id(attemptId), id(tenant), id(quizId), id(student.getId()), nextAttempt, now);
        audit.record(actorId(), "START", "LEARNING_QUIZ_ATTEMPT", attemptId.toString(),
            "Student started a timed quiz");
        return new LearningExtensionsDtos.QuizAttemptResponse(attemptId, quizId, nextAttempt, now,
            null, null, "IN_PROGRESS");
    }

    @Transactional
    public LearningExtensionsDtos.QuizAttemptResponse submitQuiz(UUID attemptId,
        LearningExtensionsDtos.QuizAnswerRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        Map<String, Object> attempt = jdbc.queryForMap("""
            select a.quiz_id, a.student_id, a.attempt_number, a.started_at, a.status,
                   q.closes_at, q.time_limit_minutes
            from learning_quiz_attempts a join learning_quizzes q
              on q.institution_id = a.institution_id and q.id = a.quiz_id
            where a.id = ? and a.institution_id = ?
            for update
            """, id(attemptId), id(tenant));
        if (!id(student.getId()).equals(id(attempt.get("student_id")))) {
            throw new AccessDeniedException("This quiz attempt belongs to another student");
        }
        if (!"IN_PROGRESS".equals(attempt.get("status"))) throw new IllegalArgumentException("Quiz attempt is already submitted");
        Instant submitted = Instant.now();
        Instant started = instant(attempt.get("started_at"));
        int minutes = ((Number) attempt.get("time_limit_minutes")).intValue();
        Instant deadline = started.plus(Duration.ofMinutes(minutes));
        Instant closeAt = instant(attempt.get("closes_at"));
        if (submitted.isAfter(deadline) || submitted.isAfter(closeAt)) {
            throw new IllegalArgumentException("Quiz attempt time has expired");
        }
        UUID quizId = uuid(attempt.get("quiz_id"));
        List<Map<String, Object>> questions = jdbc.queryForList("""
            select id, correct_answer, points from learning_quiz_questions
            where institution_id = ? and quiz_id = ? order by position_no
            """, id(tenant), id(quizId));
        BigDecimal score = BigDecimal.ZERO;
        for (Map.Entry<UUID, String> answer : request.answers().entrySet()) {
            Map<String, Object> question = questions.stream()
                .filter(row -> id(row.get("id")).equals(id(answer.getKey())))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Answer contains a question outside this quiz"));
            BigDecimal earned = answer.getValue().trim().equalsIgnoreCase(
                String.valueOf(question.get("correct_answer")).trim())
                ? (BigDecimal) question.get("points") : BigDecimal.ZERO;
            score = score.add(earned);
            jdbc.update("""
                insert into learning_quiz_answers
                  (id, institution_id, attempt_id, question_id, response_text, awarded_points)
                values (?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(attemptId), id(answer.getKey()),
                answer.getValue().trim(), earned);
        }
        jdbc.update("""
            update learning_quiz_attempts set score = ?, submitted_at = ?, status = 'SUBMITTED'
            where id = ? and institution_id = ? and status = 'IN_PROGRESS'
            """, score, submitted, id(attemptId), id(tenant));
        audit.record(actorId(), "SUBMIT", "LEARNING_QUIZ_ATTEMPT", attemptId.toString(),
            "Quiz submitted and objective answers auto-graded");
        return new LearningExtensionsDtos.QuizAttemptResponse(attemptId, quizId,
            ((Number) attempt.get("attempt_number")).intValue(), started, submitted, score, "SUBMITTED");
    }

    @Transactional
    public List<Map<String, Object>> createRubric(UUID assignmentId,
        List<LearningExtensionsDtos.RubricCriterionRequest> criteria) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        Map<String, Object> assignment = jdbc.queryForMap("""
            select offering_id, maximum_score from learning_assignments
            where id = ? and institution_id = ? for update
            """, id(assignmentId), id(tenant));
        editableOffering(uuid(assignment.get("offering_id")), tenant, actor);
        BigDecimal maximum = (BigDecimal) assignment.get("maximum_score");
        BigDecimal total = criteria.stream().map(LearningExtensionsDtos.RubricCriterionRequest::maximumPoints)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(maximum) > 0) throw new IllegalArgumentException("Rubric criteria exceed assignment maximum score");
        if (jdbc.queryForObject("select count(*) from learning_submissions where institution_id=? and assignment_id=?",
            Integer.class, id(tenant), id(assignmentId)) > 0) {
            throw new IllegalArgumentException("Rubric cannot be replaced after submissions exist");
        }
        jdbc.update("delete from learning_rubric_criteria where institution_id = ? and assignment_id = ?",
            id(tenant), id(assignmentId));
        int position = 1;
        for (LearningExtensionsDtos.RubricCriterionRequest criterion : criteria) {
            jdbc.update("""
                insert into learning_rubric_criteria
                  (id, institution_id, assignment_id, position_no, title, description, maximum_points)
                values (?, ?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(assignmentId), position++,
                criterion.title().trim(), clean(criterion.description()), criterion.maximumPoints());
        }
        audit.record(actor, "CREATE", "LEARNING_RUBRIC", assignmentId.toString(), "Assignment rubric configured");
        return jdbc.queryForList("""
            select id, position_no, title, description, maximum_points from learning_rubric_criteria
            where institution_id = ? and assignment_id = ? order by position_no
            """, id(tenant), id(assignmentId));
    }

    @Transactional
    public BigDecimal gradeWithRubric(UUID submissionId, LearningExtensionsDtos.RubricScoreRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        Map<String, Object> submission = jdbc.queryForMap("""
            select s.assignment_id, s.score, a.offering_id
            from learning_submissions s join learning_assignments a
              on a.institution_id = s.institution_id and a.id = s.assignment_id
            where s.id = ? and s.institution_id = ? for update
            """, id(submissionId), id(tenant));
        editableOffering(uuid(submission.get("offering_id")), tenant, actor);
        if (submission.get("score") != null) {
            throw new IllegalArgumentException("A previously recorded grade is preserved; use the existing grade workflow");
        }
        List<Map<String, Object>> criteria = jdbc.queryForList("""
            select id, maximum_points from learning_rubric_criteria
            where institution_id = ? and assignment_id = ?
            """, id(tenant), id(submission.get("assignment_id")));
        if (criteria.isEmpty() || request.scores().size() != criteria.size()) {
            throw new IllegalArgumentException("Provide a score for every rubric criterion");
        }
        BigDecimal score = BigDecimal.ZERO;
        for (Map<String, Object> criterion : criteria) {
            UUID criterionId = uuid(criterion.get("id"));
            BigDecimal maxPoints = (BigDecimal) criterion.get("maximum_points");
            BigDecimal points = request.scores().get(criterionId);
            if (points == null || points.compareTo(BigDecimal.ZERO) < 0 || points.compareTo(maxPoints) > 0) {
                throw new IllegalArgumentException("Rubric score is outside criterion maximum");
            }
            score = score.add(points);
            jdbc.update("""
                insert into learning_rubric_scores
                  (id, institution_id, submission_id, criterion_id, points, feedback, graded_by)
                values (?, ?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(submissionId), id(criterionId), points,
                clean(request.feedback()), id(actor));
        }
        jdbc.update("""
            update learning_submissions set score = ?, feedback = ?, graded_by = ?, graded_at = current_timestamp
            where id = ? and institution_id = ? and score is null
            """, score, clean(request.feedback()), id(actor), id(submissionId), id(tenant));
        syncConfiguredGradebook(uuid(submission.get("offering_id")));
        audit.record(actor, "RUBRIC_GRADE", "LEARNING_SUBMISSION", submissionId.toString(),
            "Submission graded against the configured rubric");
        return score;
    }

    @Transactional
    public LearningExtensionsDtos.GradebookSyncResponse syncGradebook(
        LearningExtensionsDtos.GradebookSyncRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        CourseOffering offering = editableOffering(request.offeringId(), tenant, actor);
        if (request.assessmentWeight().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Assessment weight cannot exceed 100%");
        }
        jdbc.update("""
            insert into learning_gradebook_mappings
              (id, institution_id, offering_id, assessment_weight, configured_by)
            values (?, ?, ?, ?, ?)
            on duplicate key update assessment_weight = values(assessment_weight),
              configured_by = values(configured_by), updated_at = current_timestamp
            """, id(UUID.randomUUID()), id(tenant), id(offering.getId()),
            request.assessmentWeight(), id(actor));
        AssessmentComponent component = components.findAllByInstitutionIdAndOfferingId(tenant, offering.getId()).stream()
            .filter(row -> "LMS_CA".equalsIgnoreCase(row.getCode())).findFirst().orElse(null);
        if (component == null) {
            BigDecimal currentWeight = components.findAllByInstitutionIdAndOfferingId(tenant, offering.getId()).stream()
                .map(AssessmentComponent::getWeight).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (currentWeight.add(request.assessmentWeight()).compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("Configured examination components leave insufficient assessment weight");
            }
            component = new AssessmentComponent(offering.getId(), "LMS_CA", "Verified LMS coursework",
                request.assessmentWeight(), new BigDecimal("100.00"));
            component.assignInstitutionId(tenant);
            components.save(component);
        } else if (component.getStatus() != AssessmentStatus.DRAFT
            || component.getWeight().compareTo(request.assessmentWeight()) != 0) {
            throw new IllegalArgumentException("Existing LMS coursework component is not editable or has a different weight");
        }
        List<Map<String, Object>> submissions = jdbc.queryForList("""
            select r.student_id, sum(work.earned) earned, sum(work.possible) possible
            from course_registrations r
            left join (
                select a.institution_id, a.offering_id, a.id task_id, s.student_id,
                       s.score earned, a.maximum_score possible
                from learning_assignments a
                join learning_submissions s
                  on s.institution_id = a.institution_id and s.assignment_id = a.id
                where a.published = true and a.due_at <= current_timestamp and s.score is not null
                union all
                select q.institution_id, q.offering_id, q.id task_id, a.student_id,
                       max(a.score) earned, sum(question.points) possible
                from learning_quizzes q
                join learning_quiz_attempts a
                  on a.institution_id = q.institution_id and a.quiz_id = q.id and a.status = 'SUBMITTED'
                join learning_quiz_questions question
                  on question.institution_id = q.institution_id and question.quiz_id = q.id
                where q.published = true and q.closes_at <= current_timestamp
                group by q.institution_id, q.offering_id, q.id, a.student_id
            ) work on work.institution_id = r.institution_id
                 and work.offering_id = r.offering_id and work.student_id = r.student_id
            where r.institution_id = ? and r.offering_id = ? and r.status = 'REGISTERED'
            group by r.student_id
            having count(work.task_id) > 0
               and count(work.task_id) = (
                   select count(*) from learning_assignments a
                   where a.institution_id = r.institution_id and a.offering_id = r.offering_id
                     and a.published = true and a.due_at <= current_timestamp
               ) + (
                   select count(*) from learning_quizzes q
                   where q.institution_id = r.institution_id and q.offering_id = r.offering_id
                     and q.published = true and q.closes_at <= current_timestamp
               )
            """, id(tenant), id(offering.getId()));
        int updated = 0;
        int skipped = 0;
        for (Map<String, Object> row : submissions) {
            UUID studentId = uuid(row.get("student_id"));
            BigDecimal earned = (BigDecimal) row.get("earned");
            BigDecimal possible = (BigDecimal) row.get("possible");
            if (possible == null || possible.signum() <= 0) continue;
            BigDecimal score = earned.multiply(new BigDecimal("100"))
                .divide(possible, 3, RoundingMode.HALF_UP).min(new BigDecimal("100"));
            AssessmentMark mark = marks.findByInstitutionIdAndComponentIdAndStudentIdForUpdate(
                tenant, component.getId(), studentId).orElse(null);
            if (mark == null) {
                mark = new AssessmentMark(component.getId(), studentId, score, actor);
                mark.assignInstitutionId(tenant);
                marks.save(mark);
                jdbc.update("""
                    insert into learning_gradebook_sync_state
                      (id, institution_id, offering_id, student_id, component_id, last_synced_score)
                    values (?, ?, ?, ?, ?, ?)
                    on duplicate key update component_id = values(component_id),
                      last_synced_score = values(last_synced_score), updated_at = current_timestamp
                    """, id(UUID.randomUUID()), id(tenant), id(offering.getId()), id(studentId),
                    id(component.getId()), score);
                updated++;
            } else if (mark.getStatus() == MarkStatus.DRAFT && hasUnmodifiedSyncState(
                tenant, offering.getId(), studentId, mark.getScore())) {
                mark.setScore(score, actor);
                jdbc.update("""
                    update learning_gradebook_sync_state
                    set last_synced_score = ?, updated_at = current_timestamp
                    where institution_id = ? and offering_id = ? and student_id = ?
                    """, score, id(tenant), id(offering.getId()), id(studentId));
                updated++;
            } else {
                skipped++;
            }
        }
        audit.record(actor, "SYNC_GRADEBOOK", "ASSESSMENT_COMPONENT", component.getId().toString(),
            "Verified coursework totals synced; existing marks were preserved");
        return new LearningExtensionsDtos.GradebookSyncResponse(component.getId(), updated, skipped, submissions.size());
    }

    @Transactional
    public void syncConfiguredGradebook(UUID offeringId) {
        UUID tenant = TenantContext.requireInstitutionId();
        String weight = jdbc.query("""
            select assessment_weight from learning_gradebook_mappings
            where institution_id = ? and offering_id = ?
            """, rs -> rs.next() ? rs.getString(1) : null, id(tenant), id(offeringId));
        if (weight == null) return;
        syncGradebook(new LearningExtensionsDtos.GradebookSyncRequest(offeringId, new BigDecimal(weight)));
    }

    @Transactional
    public UUID createAnnouncement(LearningExtensionsDtos.AnnouncementRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        editableOffering(request.offeringId(), tenant, actor);
        UUID announcementId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_announcements (id, institution_id, offering_id, title, body, created_by)
            values (?, ?, ?, ?, ?, ?)
            """, id(announcementId), id(tenant), id(request.offeringId()), request.title().trim(),
            request.body().trim(), id(actor));
        audit.record(actor, "CREATE", "LEARNING_ANNOUNCEMENT", announcementId.toString(), "Course announcement published");
        return announcementId;
    }

    @Transactional(readOnly = true)
    public List<LearningExtensionsDtos.AnnouncementResponse> announcements() {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<UUID> offeringIds = registrations.findByInstitutionIdAndStudentIdAndStatus(
                tenant, student.getId(), RegistrationStatus.REGISTERED).stream()
            .map(row -> row.getOfferingId()).filter(java.util.Objects::nonNull).distinct().toList();
        if (offeringIds.isEmpty()) return List.of();
        String placeholders = String.join(",", java.util.Collections.nCopies(offeringIds.size(), "?"));
        return jdbc.query("""
            select a.id, a.offering_id, a.title, a.body, a.published_at,
                   case when r.id is null then false else true end as read
            from learning_announcements a left join learning_read_receipts r
              on r.institution_id = a.institution_id and r.announcement_id = a.id and r.student_id = ?
            where a.institution_id = ? and a.offering_id in (%s)
            order by a.published_at desc
            """.formatted(placeholders), rs -> {
            List<LearningExtensionsDtos.AnnouncementResponse> rows = new ArrayList<>();
            while (rs.next()) rows.add(new LearningExtensionsDtos.AnnouncementResponse(
                UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("offering_id")),
                rs.getString("title"), rs.getString("body"), rs.getTimestamp("published_at").toInstant(),
                rs.getBoolean("read")));
            return rows;
        }, argsWithStudentFirst(tenant, offeringIds, student.getId()));
    }

    @Transactional
    public void markAnnouncementRead(UUID announcementId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        String offering = jdbc.query("""
            select offering_id from learning_announcements where id = ? and institution_id = ?
            """, rs -> rs.next() ? rs.getString(1) : null, id(announcementId), id(tenant));
        if (offering == null) throw new IllegalArgumentException("Announcement not found");
        requireRegistered(student.getId(), UUID.fromString(offering), tenant);
        jdbc.update("""
            insert into learning_read_receipts (id, institution_id, announcement_id, student_id)
            values (?, ?, ?, ?)
            on duplicate key update read_at = read_at
            """, id(UUID.randomUUID()), id(tenant), id(announcementId), id(student.getId()));
    }

    @Transactional
    public UUID createForumThread(LearningExtensionsDtos.ThreadRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        requireRegistered(currentStudent.currentStudent().getId(), request.offeringId(), tenant);
        UUID threadId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_forum_threads
              (id, institution_id, offering_id, title, created_by) values (?, ?, ?, ?, ?)
            """, id(threadId), id(tenant), id(request.offeringId()), request.title().trim(), id(actor));
        insertForumPost(tenant, threadId, null, actor, request.body());
        return threadId;
    }

    @Transactional
    public UUID replyToForumThread(UUID threadId, LearningExtensionsDtos.ForumPostRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        Student student = currentStudent.currentStudent();
        Map<String, Object> thread = jdbc.queryForMap("""
            select offering_id, locked from learning_forum_threads where id = ? and institution_id = ?
            """, id(threadId), id(tenant));
        requireRegistered(student.getId(), uuid(thread.get("offering_id")), tenant);
        if (Boolean.TRUE.equals(thread.get("locked"))) throw new IllegalArgumentException("Forum thread is locked");
        if (request.parentPostId() != null) {
            Integer exists = jdbc.queryForObject("""
                select count(*) from learning_forum_posts where id = ? and institution_id = ? and thread_id = ?
                """, Integer.class, id(request.parentPostId()), id(tenant), id(threadId));
            if (exists == null || exists == 0) throw new IllegalArgumentException("Reply parent post is not in this thread");
        }
        return insertForumPost(tenant, threadId, request.parentPostId(), actor, request.body());
    }

    @Transactional(readOnly = true)
    public List<LearningExtensionsDtos.ForumThreadResponse> forumThreads(UUID offeringId) {
        UUID tenant = TenantContext.requireInstitutionId();
        requireRegistered(currentStudent.currentStudent().getId(), offeringId, tenant);
        List<Map<String, Object>> threads = jdbc.queryForList("""
            select id, offering_id, title, created_by, created_at, locked
            from learning_forum_threads where institution_id = ? and offering_id = ?
            order by created_at desc
            """, id(tenant), id(offeringId));
        return threads.stream().map(thread -> {
            UUID threadId = uuid(thread.get("id"));
            List<Map<String, Object>> posts = jdbc.queryForList("""
                select id, parent_post_id, author_id, body, created_at
                from learning_forum_posts where institution_id = ? and thread_id = ?
                order by created_at
                """, id(tenant), id(threadId));
            return new LearningExtensionsDtos.ForumThreadResponse(threadId, uuid(thread.get("offering_id")),
                String.valueOf(thread.get("title")), uuid(thread.get("created_by")),
                instant(thread.get("created_at")), Boolean.TRUE.equals(thread.get("locked")), posts);
        }).toList();
    }

    @Transactional
    public UUID createIntegration(LearningExtensionsDtos.IntegrationRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        editableOffering(request.offeringId(), tenant, actor);
        if (!request.launchUrl().startsWith("https://")) throw new IllegalArgumentException("Integration URL must use HTTPS");
        String config = clean(request.configurationJson());
        if (!config.isEmpty()) {
            try {
                if (containsSecretKey(objectMapper.readTree(config))) {
                    throw new IllegalArgumentException("Integration credentials must be provided through secret configuration, not stored in course metadata");
                }
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("Integration configuration must be valid JSON", e);
            }
        } else config = "{}";
        UUID integrationId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_course_integrations
              (id, institution_id, offering_id, integration_type, title, launch_url,
               enabled, configuration_json, created_by)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, id(integrationId), id(tenant), id(request.offeringId()),
            request.integrationType().toUpperCase(Locale.ROOT), request.title().trim(),
            request.launchUrl().trim(), request.enabled(), config, id(actor));
        return integrationId;
    }

    @Transactional(readOnly = true)
    public List<LearningExtensionsDtos.StudentIntegrationResponse> studentIntegrations() {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<UUID> offeringIds = registrations.findByInstitutionIdAndStudentIdAndStatus(
                tenant, student.getId(), RegistrationStatus.REGISTERED).stream()
            .map(row -> row.getOfferingId()).filter(java.util.Objects::nonNull).distinct().toList();
        if (offeringIds.isEmpty()) return List.of();
        String placeholders = String.join(",", java.util.Collections.nCopies(offeringIds.size(), "?"));
        List<Object> args = new ArrayList<>();
        args.add(id(tenant));
        args.addAll(offeringIds.stream().map(LearningExtensionsService::id).toList());
        return jdbc.query("""
            select id, offering_id, integration_type, title
            from learning_course_integrations
            where institution_id = ? and offering_id in (%s) and enabled = true
            order by created_at desc
            """.formatted(placeholders), (rs, rowNum) -> new LearningExtensionsDtos.StudentIntegrationResponse(
            UUID.fromString(rs.getString("id")), UUID.fromString(rs.getString("offering_id")),
            rs.getString("integration_type"), rs.getString("title"), null,
            "/learning/student/integrations/" + rs.getString("id") + "/launch", "POST"),
            args.toArray());
    }

    @Transactional
    public LearningExtensionsDtos.IntegrationLaunchResponse launchStudentIntegration(UUID integrationId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        Map<String, Object> integration = jdbc.queryForMap("""
            select offering_id, integration_type, title, launch_url, configuration_json
            from learning_course_integrations
            where id = ? and institution_id = ? and enabled = true
            """, id(integrationId), id(tenant));
        UUID offeringId = uuid(integration.get("offering_id"));
        requireRegistered(student.getId(), offeringId, tenant);
        String type = String.valueOf(integration.get("integration_type")).toUpperCase(Locale.ROOT);
        String launchUrl = String.valueOf(integration.get("launch_url"));
        com.fasterxml.jackson.databind.JsonNode config;
        try {
            config = objectMapper.readTree(String.valueOf(integration.get("configuration_json")));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Stored integration configuration is invalid", e);
        }
        Instant now = Instant.now();
        Instant expires = now.plus(Duration.ofMinutes(5));
        if ("SCORM".equals(type)) {
            String sessionToken = newLaunchToken();
            int sessionMinutes = Math.max(5, Math.min(480, scormSessionMinutes));
            expires = now.plus(Duration.ofMinutes(sessionMinutes));
            jdbc.update("""
                insert into learning_scorm_sessions
                  (id, institution_id, integration_id, student_id, token_hash, expires_at)
                values (?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(integrationId), id(student.getId()),
                sha256(sessionToken), expires);
            return new LearningExtensionsDtos.IntegrationLaunchResponse(integrationId, type, launchUrl,
                "SCORM_API", Map.of(), sessionToken,
                "/learning/student/integrations/" + integrationId + "/scorm-runtime", expires);
        }
        if ("LTI".equals(type)) {
            String clientId = config.path("clientId").asText("").trim();
            String deploymentId = config.path("deploymentId").asText("").trim();
            String targetLinkUri = config.path("targetLinkUri").asText(launchUrl).trim();
            if (clientId.isBlank() || deploymentId.isBlank() || !targetLinkUri.startsWith("https://")) {
                throw new IllegalStateException("LTI integrations require HTTPS targetLinkUri, clientId, and deploymentId configuration");
            }
            String token = createLtiLaunchToken(integrationId, offeringId, student, clientId,
                deploymentId, targetLinkUri, now, expires);
            return new LearningExtensionsDtos.IntegrationLaunchResponse(integrationId, type, launchUrl,
                "POST", Map.of("id_token", token, "state", newLaunchToken()), null, null, expires);
        }
        if ("VIDEO".equals(type)) {
            String ticket = newLaunchToken();
            jdbc.update("""
                insert into learning_integration_launch_tickets
                  (id, institution_id, integration_id, student_id, token_hash, expires_at)
                values (?, ?, ?, ?, ?, ?)
                """, id(UUID.randomUUID()), id(tenant), id(integrationId), id(student.getId()),
                sha256(ticket), expires);
            String signedUrl = UriComponentsBuilder.fromUriString(launchUrl)
                .queryParam("tims_launch", ticket).build().encode().toUriString();
            return new LearningExtensionsDtos.IntegrationLaunchResponse(integrationId, type, signedUrl,
                "GET", Map.of(), null,
                "/learning/webhooks/integration-launch/" + tenant + "/exchange", expires);
        }
        throw new IllegalArgumentException("Unsupported course integration type");
    }

    @Transactional(readOnly = true)
    public LearningExtensionsDtos.ScormRuntimeResponse readScormRuntime(UUID integrationId, String token) {
        return scormRuntime(integrationId, token, null, false);
    }

    @Transactional
    public LearningExtensionsDtos.ScormRuntimeResponse commitScormRuntime(UUID integrationId, String token,
        LearningExtensionsDtos.ScormRuntimeRequest request) {
        if (request.lessonStatus() == null && request.score() == null
            && request.suspendData() == null && request.totalTime() == null) {
            throw new IllegalArgumentException("At least one SCORM runtime field must be provided");
        }
        return scormRuntime(integrationId, token, request, true);
    }

    public Map<String, Object> ltiJwks() {
        RSAPrivateCrtKey privateKey = ltiPrivateKey();
        String modulus = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(unsignedBytes(privateKey.getModulus().toByteArray()));
        String exponent = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(unsignedBytes(privateKey.getPublicExponent().toByteArray()));
        return Map.of("keys", List.of(Map.of("kty", "RSA", "use", "sig", "alg", "RS256",
            "kid", configuredLtiKeyId(), "n", modulus, "e", exponent)));
    }

    private LearningExtensionsDtos.ScormRuntimeResponse scormRuntime(UUID integrationId, String token,
        LearningExtensionsDtos.ScormRuntimeRequest update, boolean commit) {
        UUID tenant = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        if (token == null || token.length() < 32 || token.length() > 128) {
            throw new AccessDeniedException("Invalid or expired SCORM session token");
        }
        String sql = """
            select lesson_status, score, suspend_data, total_time, started_at, expires_at
            from learning_scorm_sessions
            where institution_id = ? and integration_id = ? and student_id = ? and token_hash = ?
              and expires_at > current_timestamp
            """ + (commit ? " for update" : "");
        List<Map<String, Object>> rows = jdbc.queryForList(sql, id(tenant), id(integrationId),
            id(student.getId()), sha256(token));
        if (rows.isEmpty()) throw new AccessDeniedException("Invalid or expired SCORM session token");
        requireRegistered(student.getId(), integrationOffering(tenant, integrationId), tenant);
        if (commit) {
            jdbc.update("""
                update learning_scorm_sessions
                set lesson_status = coalesce(?, lesson_status),
                    score = coalesce(?, score),
                    suspend_data = coalesce(?, suspend_data),
                    total_time = coalesce(?, total_time),
                    last_accessed_at = current_timestamp
                where institution_id = ? and integration_id = ? and student_id = ?
                  and token_hash = ? and expires_at > current_timestamp
                """, update.lessonStatus(), update.score(), update.suspendData(), update.totalTime(),
                id(tenant), id(integrationId), id(student.getId()), sha256(token));
            rows = jdbc.queryForList(sql, id(tenant), id(integrationId), id(student.getId()), sha256(token));
        }
        Map<String, Object> row = rows.getFirst();
        return new LearningExtensionsDtos.ScormRuntimeResponse(integrationId,
            String.valueOf(row.get("lesson_status")), (BigDecimal) row.get("score"),
            row.get("suspend_data") == null ? null : String.valueOf(row.get("suspend_data")),
            String.valueOf(row.get("total_time")), instant(row.get("started_at")),
            instant(row.get("expires_at")));
    }

    private UUID integrationOffering(UUID tenant, UUID integrationId) {
        return integrationOfferingForType(tenant, integrationId, "SCORM");
    }

    private UUID integrationOfferingForType(UUID tenant, UUID integrationId, String integrationType) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
            select offering_id from learning_course_integrations
            where id = ? and institution_id = ? and enabled = true and integration_type = ?
            """, id(integrationId), id(tenant), integrationType);
        if (rows.isEmpty()) throw new IllegalArgumentException("Enabled " + integrationType + " integration not found");
        return uuid(rows.getFirst().get("offering_id"));
    }

    private String createLtiLaunchToken(UUID integrationId, UUID offeringId, Student student,
        String clientId, String deploymentId, String targetLinkUri, Instant issuedAt, Instant expiresAt) {
        if (ltiPlatformIssuer == null || !ltiPlatformIssuer.trim().startsWith("https://")) {
            throw new IllegalStateException("LTI platform issuer must be configured as an HTTPS URL");
        }
        Map<String, Object> resourceLink = Map.of("id", id(integrationId));
        Map<String, Object> context = Map.of("id", id(offeringId), "label", id(offeringId),
            "title", "Course offering " + id(offeringId));
        return Jwts.builder()
            .issuer(ltiPlatformIssuer.trim())
            .subject(id(student.getId()))
            .audience().add(clientId).and()
            .issuedAt(Date.from(issuedAt))
            .expiration(Date.from(expiresAt))
            .id(newLaunchToken())
            .claim("nonce", newLaunchToken())
            .claim("name", student.getFirstName() + " " + student.getLastName())
            .claim("https://purl.imsglobal.org/spec/lti/claim/message_type", "LtiResourceLinkRequest")
            .claim("https://purl.imsglobal.org/spec/lti/claim/version", "1.3.0")
            .claim("https://purl.imsglobal.org/spec/lti/claim/deployment_id", deploymentId)
            .claim("https://purl.imsglobal.org/spec/lti/claim/target_link_uri", targetLinkUri)
            .claim("https://purl.imsglobal.org/spec/lti/claim/resource_link", resourceLink)
            .claim("https://purl.imsglobal.org/spec/lti/claim/context", context)
            .claim("https://purl.imsglobal.org/spec/lti/claim/roles",
                List.of("http://purl.imsglobal.org/vocab/lis/v2/membership#Learner"))
            .header().keyId(configuredLtiKeyId()).and()
            .signWith(ltiPrivateKey(), Jwts.SIG.RS256)
            .compact();
    }

    private RSAPrivateCrtKey ltiPrivateKey() {
        if (ltiSigningKeyEncoded == null || ltiSigningKeyEncoded.isBlank()) {
            throw new IllegalStateException("LTI PKCS#8 private signing key is not configured");
        }
        try {
            String key = ltiSigningKeyEncoded.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", "");
            byte[] bytes = Base64.getDecoder().decode(key);
            var generated = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));
            if (!(generated instanceof RSAPrivateCrtKey rsaKey)) {
                throw new IllegalStateException("LTI signing key must be an RSA PKCS#8 private key");
            }
            return rsaKey;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("LTI signing key is not a valid RSA PKCS#8 key", ex);
        }
    }

    private String configuredLtiKeyId() {
        if (ltiKeyId == null || ltiKeyId.isBlank()) {
            throw new IllegalStateException("LTI signing key identifier is not configured");
        }
        return ltiKeyId.trim();
    }

    private String newLaunchToken() {
        byte[] value = new byte[32];
        SECURE_RANDOM.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Could not hash integration session token", ex);
        }
    }

    private byte[] unsignedBytes(byte[] value) {
        return value.length > 1 && value[0] == 0 ? java.util.Arrays.copyOfRange(value, 1, value.length) : value;
    }

    @Transactional
    public LearningExtensionsDtos.IntegrationAttendanceResponse acceptIntegrationAttendance(
        UUID tenant, LearningExtensionsDtos.IntegrationAttendanceWebhookRequest request, String signature) {
        if (integrationWebhookSecret == null || integrationWebhookSecret.length() < 32) {
            throw new IllegalStateException("An integration webhook secret of at least 32 characters is required");
        }
        String reference = request.eventReference().trim();
        String canonical = String.join("|", id(tenant), id(request.integrationId()), id(request.studentId()),
            reference, Integer.toString(request.attendedMinutes()));
        byte[] expected = hmac(integrationWebhookSecret, canonical);
        byte[] supplied;
        try {
            String encoded = signature == null ? "" : signature.trim();
            if (encoded.regionMatches(true, 0, "sha256=", 0, 7)) encoded = encoded.substring(7);
            supplied = HexFormat.of().parseHex(encoded);
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid integration attendance signature");
        }
        if (!MessageDigest.isEqual(expected, supplied)) {
            throw new AccessDeniedException("Invalid integration attendance signature");
        }
        List<Map<String, Object>> integrations = jdbc.queryForList("""
            select offering_id, integration_type from learning_course_integrations
            where id = ? and institution_id = ? and enabled = true
            """, id(request.integrationId()), id(tenant));
        if (integrations.isEmpty()
            || !"VIDEO".equalsIgnoreCase(String.valueOf(integrations.getFirst().get("integration_type")))) {
            throw new IllegalArgumentException("Enabled video integration not found");
        }
        requireRegistered(request.studentId(), uuid(integrations.getFirst().get("offering_id")), tenant);
        jdbc.update("""
            insert into learning_integration_attendance
              (id, institution_id, integration_id, student_id, event_reference, attended_minutes, received_at)
            values (?, ?, ?, ?, ?, ?, ?)
            on duplicate key update event_reference = values(event_reference)
            """, id(UUID.randomUUID()), id(tenant), id(request.integrationId()), id(request.studentId()),
            reference, request.attendedMinutes(), Instant.now());
        Map<String, Object> saved = jdbc.queryForMap("""
            select attended_minutes, received_at from learning_integration_attendance
            where institution_id = ? and integration_id = ? and student_id = ? and event_reference = ?
            """, id(tenant), id(request.integrationId()), id(request.studentId()), reference);
        int savedMinutes = ((Number) saved.get("attended_minutes")).intValue();
        if (savedMinutes != request.attendedMinutes()) {
            throw new IllegalArgumentException("Attendance event reference was already used with a different duration");
        }
        Instant receivedAt = instant(saved.get("received_at"));
        audit.recordForInstitution(tenant, null, "VIDEO_ATTENDANCE_WEBHOOK", "LEARNING_INTEGRATION",
            request.integrationId().toString(), "Signed attendance event accepted");
        return new LearningExtensionsDtos.IntegrationAttendanceResponse(request.integrationId(),
            request.studentId(), reference, request.attendedMinutes(), receivedAt);
    }

    @Transactional(readOnly = true)
    public List<LearningExtensionsDtos.IntegrationAttendanceResponse> integrationAttendance(UUID integrationId) {
        UUID tenant = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        List<Map<String, Object>> integrations = jdbc.queryForList("""
            select offering_id from learning_course_integrations
            where id = ? and institution_id = ?
            """, id(integrationId), id(tenant));
        if (integrations.isEmpty()) throw new IllegalArgumentException("Learning integration not found");
        editableOffering(uuid(integrations.getFirst().get("offering_id")), tenant, actor);
        return jdbc.query("""
            select student_id, event_reference, attended_minutes, received_at
            from learning_integration_attendance
            where institution_id = ? and integration_id = ?
            order by received_at desc
            """, (rs, rowNum) -> new LearningExtensionsDtos.IntegrationAttendanceResponse(
                integrationId, UUID.fromString(rs.getString("student_id")), rs.getString("event_reference"),
                rs.getInt("attended_minutes"), rs.getTimestamp("received_at").toInstant()),
            id(tenant), id(integrationId));
    }

    @Transactional
    public LearningExtensionsDtos.PlagiarismResponse acceptPlagiarismWebhook(
        UUID tenant, LearningExtensionsDtos.PlagiarismWebhookRequest request, String signature) {
        if (plagiarismWebhookSecret == null || plagiarismWebhookSecret.length() < 32) {
            throw new IllegalStateException("A plagiarism webhook secret of at least 32 characters is required");
        }
        String canonical = String.join("|", id(tenant), id(request.submissionId()), request.provider().trim(),
            request.providerReference() == null ? "" : request.providerReference().trim(),
            request.similarityPercent().stripTrailingZeros().toPlainString());
        byte[] expected = hmac(plagiarismWebhookSecret, canonical);
        byte[] supplied;
        try {
            String encoded = signature == null ? "" : signature.trim();
            if (encoded.regionMatches(true, 0, "sha256=", 0, 7)) encoded = encoded.substring(7);
            supplied = HexFormat.of().parseHex(encoded);
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid plagiarism webhook signature");
        }
        if (!MessageDigest.isEqual(expected, supplied)) throw new AccessDeniedException("Invalid plagiarism webhook signature");
        Integer exists = jdbc.queryForObject("""
            select count(*) from learning_submissions where id = ? and institution_id = ?
            """, Integer.class, id(request.submissionId()), id(tenant));
        if (exists == null || exists == 0) throw new IllegalArgumentException("Learning submission not found");
        UUID reportId = UUID.randomUUID();
        Instant received = Instant.now();
        jdbc.update("""
            insert into learning_plagiarism_reports
              (id, institution_id, submission_id, provider, provider_reference, similarity_percent, received_at)
            values (?, ?, ?, ?, ?, ?, ?)
            """, id(reportId), id(tenant), id(request.submissionId()), request.provider().trim(),
            clean(request.providerReference()), request.similarityPercent(), received);
        audit.recordForInstitution(tenant, null, "PLAGIARISM_REPORT", "LEARNING_SUBMISSION",
            request.submissionId().toString(), "Signed provider webhook received");
        return new LearningExtensionsDtos.PlagiarismResponse(reportId, request.submissionId(),
            request.provider().trim(), clean(request.providerReference()), request.similarityPercent(), received);
    }

    private UUID insertForumPost(UUID tenant, UUID threadId, UUID parentId, UUID actor, String body) {
        UUID postId = UUID.randomUUID();
        jdbc.update("""
            insert into learning_forum_posts
              (id, institution_id, thread_id, parent_post_id, author_id, body)
            values (?, ?, ?, ?, ?, ?)
            """, id(postId), id(tenant), id(threadId), parentId == null ? null : id(parentId),
            id(actor), body.trim());
        return postId;
    }

    private CourseOffering editableOffering(UUID offeringId, UUID tenant, UUID actor) {
        CourseOffering offering = offerings.findByIdAndInstitutionId(offeringId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        if (!hasAuthority("learning:manage") && !hasAuthority("learning:write")
            && !hasAuthority("learning:grade")) throw new AccessDeniedException("Learning write permission is required");
        if (!hasAuthority("learning:manage") && offering.getAssignedStaffId() != null
            && !actor.equals(offering.getAssignedStaffId())) {
            throw new AccessDeniedException("Only the assigned lecturer can manage this course offering");
        }
        return offering;
    }

    private void requireRegistered(UUID studentId, UUID offeringId, UUID tenant) {
        if (!registrations.existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
            tenant, studentId, offeringId, RegistrationStatus.REGISTERED)) {
            throw new AccessDeniedException("Student is not registered for this course offering");
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Could not encode quiz options", e);
        }
    }

    private boolean hasUnmodifiedSyncState(UUID tenant, UUID offeringId, UUID studentId, BigDecimal score) {
        if (score == null) return false;
        List<BigDecimal> values = jdbc.query("""
            select last_synced_score from learning_gradebook_sync_state
            where institution_id = ? and offering_id = ? and student_id = ?
            """, (rs, rowNum) -> rs.getBigDecimal(1),
            id(tenant), id(offeringId), id(studentId));
        return values.size() == 1 && values.get(0).compareTo(score) == 0;
    }

    private boolean containsSecretKey(com.fasterxml.jackson.databind.JsonNode node) {
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var field = fields.next();
                String key = field.getKey().toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
                if (key.contains("secret") || key.contains("password") || key.contains("token")
                    || key.contains("apikey")) return true;
                if (containsSecretKey(field.getValue())) return true;
            }
        } else if (node.isArray()) {
            for (var child : node) if (containsSecretKey(child)) return true;
        }
        return false;
    }

    private static byte[] hmac(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Could not verify plagiarism webhook signature", e);
        }
    }

    private static Instant instant(Object value) {
        if (value instanceof java.sql.Timestamp timestamp) return timestamp.toInstant();
        if (value instanceof Instant instant) return instant;
        return Instant.parse(String.valueOf(value));
    }

    private static UUID uuid(Object value) {
        return UUID.fromString(id(value));
    }

    private static String id(Object value) {
        return value instanceof UUID uuid ? uuid.toString() : String.valueOf(value);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails tenantUser) {
            return tenantUser.getUserId();
        }
        throw new IllegalStateException("Authenticated tenant user is required");
    }

    private boolean hasAuthority(String authority) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    private Object[] argsWithStudentFirst(UUID tenant, List<UUID> offeringIds, UUID studentId) {
        List<Object> args = new ArrayList<>();
        args.add(id(studentId));
        args.add(id(tenant));
        args.addAll(offeringIds.stream().map(LearningExtensionsService::id).toList());
        return args.toArray();
    }
}
