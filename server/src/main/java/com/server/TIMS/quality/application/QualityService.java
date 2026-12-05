package com.server.TIMS.quality.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.governance.domain.ProgrammeAccreditation;
import com.server.TIMS.governance.repository.ProgrammeAccreditationRepository;
import com.server.TIMS.quality.api.QualityDtos;
import com.server.TIMS.quality.domain.QualityActionPriority;
import com.server.TIMS.quality.domain.QualityActionStatus;
import com.server.TIMS.quality.domain.QualityImprovementAction;
import com.server.TIMS.quality.domain.QualityProgrammeReview;
import com.server.TIMS.quality.domain.QualityProgrammeReviewStatus;
import com.server.TIMS.quality.domain.QualityQuestionType;
import com.server.TIMS.quality.domain.QualityReviewEvidence;
import com.server.TIMS.quality.domain.QualitySurvey;
import com.server.TIMS.quality.domain.QualitySurveyAnswer;
import com.server.TIMS.quality.domain.QualitySurveyQuestion;
import com.server.TIMS.quality.domain.QualitySurveyResponse;
import com.server.TIMS.quality.domain.QualitySurveyStatus;
import com.server.TIMS.quality.domain.QualitySurveyType;
import com.server.TIMS.quality.repository.QualityImprovementActionRepository;
import com.server.TIMS.quality.repository.QualityProgrammeReviewRepository;
import com.server.TIMS.quality.repository.QualityReviewEvidenceRepository;
import com.server.TIMS.quality.repository.QualitySurveyAnswerRepository;
import com.server.TIMS.quality.repository.QualitySurveyQuestionRepository;
import com.server.TIMS.quality.repository.QualitySurveyRepository;
import com.server.TIMS.quality.repository.QualitySurveyResponseRepository;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class QualityService {
    private static final long MINIMUM_RESULT_RESPONSES = 5;

    private final QualitySurveyRepository surveys;
    private final QualitySurveyQuestionRepository questions;
    private final QualitySurveyResponseRepository responses;
    private final QualitySurveyAnswerRepository answers;
    private final QualityProgrammeReviewRepository reviews;
    private final QualityReviewEvidenceRepository evidence;
    private final QualityImprovementActionRepository actions;
    private final ProgrammeAccreditationRepository accreditations;
    private final CourseOfferingRepository offerings;
    private final CourseUnitRepository courseUnits;
    private final AcademicPeriodRepository periods;
    private final ProgrammeRepository programmes;
    private final CourseRegistrationRepository registrations;
    private final StudentRepository students;
    private final CurrentStudentProvider currentStudent;
    private final StaffProfileRepository staffProfiles;
    private final UserAccountRepository accounts;
    private final AuditService audit;

    public QualityService(QualitySurveyRepository surveys, QualitySurveyQuestionRepository questions,
                          QualitySurveyResponseRepository responses, QualitySurveyAnswerRepository answers,
                          QualityProgrammeReviewRepository reviews, QualityReviewEvidenceRepository evidence,
                          QualityImprovementActionRepository actions,
                          ProgrammeAccreditationRepository accreditations, CourseOfferingRepository offerings,
                          CourseUnitRepository courseUnits, AcademicPeriodRepository periods,
                          ProgrammeRepository programmes, CourseRegistrationRepository registrations,
                          StudentRepository students, CurrentStudentProvider currentStudent,
                          StaffProfileRepository staffProfiles, UserAccountRepository accounts,
                          AuditService audit) {
        this.surveys = surveys;
        this.questions = questions;
        this.responses = responses;
        this.answers = answers;
        this.reviews = reviews;
        this.evidence = evidence;
        this.actions = actions;
        this.accreditations = accreditations;
        this.offerings = offerings;
        this.courseUnits = courseUnits;
        this.periods = periods;
        this.programmes = programmes;
        this.registrations = registrations;
        this.students = students;
        this.currentStudent = currentStudent;
        this.staffProfiles = staffProfiles;
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public QualityDtos.OverviewResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<QualitySurvey> surveyRows = surveys.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        List<QualityProgrammeReview> reviewRows = reviews.findAllByInstitutionIdOrderByDueOnAsc(institutionId);
        List<QualityImprovementAction> actionRows = actions.findAllByInstitutionIdOrderByDueOnAsc(institutionId);
        LocalDate today = LocalDate.now();
        return new QualityDtos.OverviewResponse(
            surveyRows.stream().filter(row -> row.getSurveyType() == QualitySurveyType.COURSE_EVALUATION
                && row.getStatus() == QualitySurveyStatus.OPEN).count(),
            reviewRows.stream().filter(row -> row.getStatus() == QualityProgrammeReviewStatus.SUBMITTED).count(),
            actionRows.stream().filter(row -> !isFinal(row.getStatus())).count(),
            actionRows.stream().filter(row -> row.getDueOn().isBefore(today) && !isFinal(row.getStatus())).count(),
            responses.countByInstitutionId(institutionId));
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.ProgrammeOption> programmeOptions() {
        return programmes.findAllByInstitutionId(TenantContext.requireInstitutionId()).stream()
            .filter(Programme::isActive)
            .map(programme -> new QualityDtos.ProgrammeOption(programme.getId(), programme.getCode(),
                programme.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.CourseOfferingOption> courseOfferingOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return offerings.findAllByInstitutionIdAndActiveTrue(institutionId).stream()
            .map(offering -> courseOfferingOption(offering, institutionId)).toList();
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.StaffOption> staffOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return staffProfiles.findAllByInstitutionIdAndEmploymentStatusOrderByEmployeeNumberAsc(
                institutionId, StaffEmploymentStatus.ACTIVE).stream()
            .map(profile -> {
                UserAccount account = account(profile.getAccountId(), institutionId);
                return new QualityDtos.StaffOption(account.getId(), profile.getEmployeeNumber(),
                    account.getFirstName() + " " + account.getLastName(), profile.getJobTitle(),
                    profile.getDepartment());
            }).toList();
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.SurveyResponse> surveys() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return surveys.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(survey -> surveyResponse(survey, institutionId)).toList();
    }

    @Transactional
    public QualityDtos.SurveyResponse createSurvey(QualityDtos.SurveyCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        validateSurveyWindow(request.opensOn(), request.closesOn());
        validateSurveyTarget(request.type(), request.courseOfferingId(), request.programmeId(), institutionId);
        QualitySurvey survey = new QualitySurvey(cleanRequired(request.title()), clean(request.description()),
            request.type(), request.courseOfferingId(), request.programmeId(), request.opensOn(),
            request.closesOn(), actorId);
        survey.assignInstitutionId(institutionId);
        surveys.save(survey);
        replaceQuestions(survey, request.questions(), institutionId);
        audit.record(actorId, "CREATE", "QUALITY_SURVEY", survey.getId().toString(),
            "Quality survey created");
        return surveyResponse(survey, institutionId);
    }

    @Transactional
    public QualityDtos.SurveyResponse updateSurvey(UUID surveyId, QualityDtos.SurveyUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualitySurvey survey = surveys.findByIdAndInstitutionIdForUpdate(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        validateSurveyWindow(request.opensOn(), request.closesOn());
        validateSurveyTarget(survey.getSurveyType(), request.courseOfferingId(), request.programmeId(),
            institutionId);
        survey.updateDraft(cleanRequired(request.title()), clean(request.description()),
            request.courseOfferingId(), request.programmeId(), request.opensOn(), request.closesOn());
        replaceQuestions(survey, request.questions(), institutionId);
        audit.record(actorId, "UPDATE", "QUALITY_SURVEY", surveyId.toString(), "Draft survey updated");
        return surveyResponse(survey, institutionId);
    }

    @Transactional
    public QualityDtos.SurveyResponse openSurvey(UUID surveyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualitySurvey survey = surveys.findByIdAndInstitutionIdForUpdate(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        if (questions.findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(institutionId, surveyId).isEmpty()) {
            throw new IllegalArgumentException("A survey needs at least one question before it can be opened");
        }
        survey.open(LocalDate.now());
        audit.record(actorId, "OPEN", "QUALITY_SURVEY", surveyId.toString(), "Survey opened for responses");
        return surveyResponse(survey, institutionId);
    }

    @Transactional
    public QualityDtos.SurveyResponse closeSurvey(UUID surveyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualitySurvey survey = surveys.findByIdAndInstitutionIdForUpdate(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        survey.close();
        audit.record(actorId, "CLOSE", "QUALITY_SURVEY", surveyId.toString(), "Survey response window closed");
        return surveyResponse(survey, institutionId);
    }

    @Transactional
    public QualityDtos.SurveyResponse publishSurveyResults(UUID surveyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualitySurvey survey = surveys.findByIdAndInstitutionIdForUpdate(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        if (responses.countByInstitutionIdAndSurveyId(institutionId, surveyId) < MINIMUM_RESULT_RESPONSES) {
            throw new IllegalArgumentException("At least five responses are required before results can be published");
        }
        survey.publishResults();
        audit.record(actorId, "PUBLISH_RESULTS", "QUALITY_SURVEY", surveyId.toString(),
            "Aggregated survey results published");
        return surveyResponse(survey, institutionId);
    }

    @Transactional(readOnly = true)
    public QualityDtos.SurveyResultsResponse surveyResults(UUID surveyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        QualitySurvey survey = surveys.findByIdAndInstitutionId(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        if (survey.getStatus() != QualitySurveyStatus.PUBLISHED) {
            throw new IllegalArgumentException("Results are available only after they have been published");
        }
        long responseCount = responses.countByInstitutionIdAndSurveyId(institutionId, surveyId);
        if (responseCount < MINIMUM_RESULT_RESPONSES) {
            return new QualityDtos.SurveyResultsResponse(surveyId, survey.getTitle(), responseCount,
                true, List.of());
        }
        List<QualitySurveyQuestion> questionRows = questions
            .findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(institutionId, surveyId);
        List<UUID> questionIds = questionRows.stream().map(QualitySurveyQuestion::getId).toList();
        Map<UUID, List<QualitySurveyAnswer>> answersByQuestion = answers
            .findAllByInstitutionIdAndQuestionIdIn(institutionId, questionIds).stream()
            .collect(Collectors.groupingBy(QualitySurveyAnswer::getQuestionId));
        List<QualityDtos.QuestionResult> results = questionRows.stream().map(question -> {
            List<String> values = answersByQuestion.getOrDefault(question.getId(), List.of()).stream()
                .map(QualitySurveyAnswer::getAnswerText).filter(value -> !value.isBlank()).toList();
            BigDecimal average = question.getQuestionType() == QualityQuestionType.RATING
                ? values.stream().map(Integer::parseInt).map(BigDecimal::valueOf)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(Math.max(values.size(), 1)), 2, RoundingMode.HALF_UP)
                : null;
            List<String> comments = question.getQuestionType() == QualityQuestionType.COMMENT
                ? values.stream().limit(30).toList() : List.of();
            return new QualityDtos.QuestionResult(question.getId(), question.getPrompt(),
                question.getQuestionType(), values.size(), average, comments);
        }).toList();
        return new QualityDtos.SurveyResultsResponse(surveyId, survey.getTitle(), responseCount,
            false, results);
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.StudentSurveyResponse> studentSurveys() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        LocalDate today = LocalDate.now();
        return surveys.findAllByInstitutionIdAndStatusOrderByOpensOnAsc(
                institutionId, QualitySurveyStatus.OPEN).stream()
            .filter(survey -> !today.isBefore(survey.getOpensOn()) && !today.isAfter(survey.getClosesOn()))
            .filter(survey -> eligible(student, survey, institutionId))
                .map(survey -> studentSurveyResponse(survey, student, institutionId)).toList();
    }

    @Transactional
    public QualityDtos.SurveySubmissionResponse submitSurveyResponse(
        UUID surveyId, QualityDtos.SurveySubmissionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student current = currentStudent.currentStudent();
        Student student = students.findByIdAndInstitutionIdForUpdate(current.getId(), institutionId)
            .orElseThrow(() -> new AccessDeniedException("Authenticated student record is unavailable"));
        QualitySurvey survey = surveys.findByIdAndInstitutionIdForUpdate(surveyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Quality survey not found"));
        LocalDate today = LocalDate.now();
        if (survey.getStatus() != QualitySurveyStatus.OPEN
            || today.isBefore(survey.getOpensOn()) || today.isAfter(survey.getClosesOn())) {
            throw new IllegalArgumentException("This survey is not currently accepting responses");
        }
        if (!eligible(student, survey, institutionId)) {
            throw new AccessDeniedException("Student is not eligible for this survey");
        }
        if (responses.existsByInstitutionIdAndSurveyIdAndStudentId(
            institutionId, surveyId, student.getId())) {
            throw new IllegalArgumentException("A response has already been submitted for this survey");
        }
        List<QualitySurveyQuestion> surveyQuestions = questions
            .findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(institutionId, surveyId);
        Map<UUID, QualityDtos.AnswerRequest> supplied = new HashMap<>();
        for (QualityDtos.AnswerRequest answer : request.answers()) {
            if (supplied.put(answer.questionId(), answer) != null) {
                throw new IllegalArgumentException("A survey question can only be answered once");
            }
        }
        if (surveyQuestions.isEmpty() || supplied.size() != surveyQuestions.size()
            || surveyQuestions.stream().anyMatch(question -> !supplied.containsKey(question.getId()))) {
            throw new IllegalArgumentException("A response is required for every survey question");
        }

        QualitySurveyResponse response = new QualitySurveyResponse(surveyId, student.getId());
        response.assignInstitutionId(institutionId);
        responses.save(response);
        List<QualitySurveyAnswer> answerRows = new ArrayList<>();
        for (QualitySurveyQuestion question : surveyQuestions) {
            String answer = clean(supplied.get(question.getId()).answer());
            if (question.getQuestionType() == QualityQuestionType.RATING) {
                int rating;
                try {
                    rating = Integer.parseInt(answer);
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException("Rating answers must be whole numbers from 1 to 5");
                }
                if (rating < 1 || rating > 5) {
                    throw new IllegalArgumentException("Rating answers must be whole numbers from 1 to 5");
                }
                answer = Integer.toString(rating);
            }
            QualitySurveyAnswer row = new QualitySurveyAnswer(response.getId(), question.getId(), answer);
            row.assignInstitutionId(institutionId);
            answerRows.add(row);
        }
        answers.saveAll(answerRows);
        return new QualityDtos.SurveySubmissionResponse(surveyId, response.getSubmittedAt());
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.ProgrammeReviewResponse> programmeReviews() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return reviews.findAllByInstitutionIdOrderByDueOnAsc(institutionId).stream()
            .map(review -> programmeReviewResponse(review, institutionId)).toList();
    }

    @Transactional
    public QualityDtos.ProgrammeReviewResponse createProgrammeReview(
        QualityDtos.ProgrammeReviewCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        Programme programme = programmes.findByIdAndInstitutionId(request.programmeId(), institutionId)
            .filter(Programme::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active programme not found"));
        validateStaff(request.leadStaffId(), institutionId);
        String year = request.academicYear().trim();
        if (reviews.existsByInstitutionIdAndProgrammeIdAndAcademicYear(
            institutionId, programme.getId(), year)) {
            throw new IllegalArgumentException("A programme review already exists for that academic year");
        }
        QualityProgrammeReview review = new QualityProgrammeReview(programme.getId(), year,
            cleanRequired(request.title()), request.dueOn(), request.leadStaffId(), actorId);
        review.assignInstitutionId(institutionId);
        reviews.save(review);
        audit.record(actorId, "CREATE", "QUALITY_PROGRAMME_REVIEW", review.getId().toString(),
            "Programme review cycle created");
        return programmeReviewResponse(review, institutionId);
    }

    @Transactional
    public QualityDtos.ProgrammeReviewResponse updateProgrammeReview(
        UUID reviewId, QualityDtos.ProgrammeReviewUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityProgrammeReview review = reviews.findByIdAndInstitutionIdForUpdate(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
        validateStaff(request.leadStaffId(), institutionId);
        review.update(cleanRequired(request.title()), request.dueOn(), request.leadStaffId(),
            cleanRequired(request.selfStudySummary()), cleanRequired(request.strengths()),
            cleanRequired(request.areasForImprovement()), cleanRequired(request.recommendations()));
        audit.record(actorId, "UPDATE", "QUALITY_PROGRAMME_REVIEW", reviewId.toString(),
            "Programme review self-study updated");
        return programmeReviewResponse(review, institutionId);
    }

    @Transactional
    public QualityDtos.ProgrammeReviewResponse submitProgrammeReview(UUID reviewId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityProgrammeReview review = reviews.findByIdAndInstitutionIdForUpdate(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
        if (review.getSelfStudySummary() == null || review.getSelfStudySummary().isBlank()
            || review.getStrengths() == null || review.getStrengths().isBlank()
            || review.getAreasForImprovement() == null || review.getAreasForImprovement().isBlank()
            || review.getRecommendations() == null || review.getRecommendations().isBlank()) {
            throw new IllegalArgumentException("Complete all self-study sections before submitting the review");
        }
        if (evidence.countByInstitutionIdAndReviewId(institutionId, reviewId) == 0) {
            throw new IllegalArgumentException("At least one evidence reference is required before submission");
        }
        review.submit();
        audit.record(actorId, "SUBMIT", "QUALITY_PROGRAMME_REVIEW", reviewId.toString(),
            "Programme review submitted for independent review");
        return programmeReviewResponse(review, institutionId);
    }

    @Transactional
    public QualityDtos.ProgrammeReviewResponse decideProgrammeReview(
        UUID reviewId, QualityDtos.ProgrammeReviewDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityProgrammeReview review = reviews.findByIdAndInstitutionIdForUpdate(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
        if (review.getCreatedBy().equals(actorId) || review.getLeadStaffId().equals(actorId)) {
            throw new IllegalArgumentException("A programme review cannot be decided by its author or lead");
        }
        review.decide(Boolean.TRUE.equals(request.approved()), actorId, cleanRequired(request.decisionNote()));
        audit.record(actorId, Boolean.TRUE.equals(request.approved()) ? "APPROVE" : "RETURN_FOR_REVISION",
            "QUALITY_PROGRAMME_REVIEW", reviewId.toString(), "Programme review decision recorded");
        return programmeReviewResponse(review, institutionId);
    }

    @Transactional
    public QualityDtos.ProgrammeReviewResponse closeProgrammeReview(UUID reviewId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityProgrammeReview review = reviews.findByIdAndInstitutionIdForUpdate(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
        boolean hasOpenActions = actions.findAllByInstitutionIdAndReviewIdOrderByDueOnAsc(
                institutionId, reviewId).stream().anyMatch(action -> !isFinal(action.getStatus()));
        if (hasOpenActions) {
            throw new IllegalArgumentException("All linked improvement actions must be verified or cancelled before closing the review");
        }
        review.close();
        audit.record(actorId, "CLOSE", "QUALITY_PROGRAMME_REVIEW", reviewId.toString(),
            "Programme review cycle closed");
        return programmeReviewResponse(review, institutionId);
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.EvidenceResponse> reviewEvidence(UUID reviewId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireReview(reviewId, institutionId);
        return evidence.findAllByInstitutionIdAndReviewIdOrderByCreatedAtDesc(institutionId, reviewId)
            .stream().map(this::evidenceResponse).toList();
    }

    @Transactional
    public QualityDtos.EvidenceResponse addReviewEvidence(UUID reviewId, QualityDtos.EvidenceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityProgrammeReview review = requireReviewForUpdate(reviewId, institutionId);
        if (review.getStatus() == QualityProgrammeReviewStatus.SUBMITTED
            || review.getStatus() == QualityProgrammeReviewStatus.CLOSED
            || review.getStatus() == QualityProgrammeReviewStatus.APPROVED) {
            throw new IllegalArgumentException("Evidence cannot be added to a submitted, approved, or closed review");
        }
        QualityReviewEvidence row = new QualityReviewEvidence(reviewId, cleanRequired(request.title()),
            cleanRequired(request.description()), cleanRequired(request.evidenceReference()), actorId);
        row.assignInstitutionId(institutionId);
        evidence.save(row);
        audit.record(actorId, "ADD_EVIDENCE", "QUALITY_PROGRAMME_REVIEW", reviewId.toString(),
            "Programme review evidence reference added");
        return evidenceResponse(row);
    }

    @Transactional(readOnly = true)
    public List<QualityDtos.ImprovementActionResponse> improvementActions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return actions.findAllByInstitutionIdOrderByDueOnAsc(institutionId).stream()
            .map(action -> improvementActionResponse(action, institutionId)).toList();
    }

    @Transactional
    public QualityDtos.ImprovementActionResponse createImprovementAction(
        QualityDtos.ImprovementActionCreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        validateStaff(request.ownerStaffId(), institutionId);
        String sourceType = request.sourceType() == null
            ? request.reviewId() == null ? "FINDING" : "REVIEW_RECOMMENDATION"
            : request.sourceType().trim().toUpperCase(java.util.Locale.ROOT);
        UUID reviewId = request.reviewId();
        UUID sourceReferenceId = request.sourceReferenceId();
        String sourceDescription = clean(request.sourceDescription());
        if ("FINDING".equals(sourceType)) {
            if (sourceReferenceId != null) {
                throw new IllegalArgumentException("Standalone findings cannot reference another source record");
            }
            if (sourceDescription.isBlank()) sourceDescription = request.description();
            sourceDescription = cleanRequired(sourceDescription);
        } else if ("REVIEW_RECOMMENDATION".equals(sourceType)) {
            if (sourceReferenceId == null) sourceReferenceId = reviewId;
            if (sourceReferenceId == null || (reviewId != null && !reviewId.equals(sourceReferenceId))) {
                throw new IllegalArgumentException("A matching programme review is required for this recommendation");
            }
            QualityProgrammeReview review = requireReview(sourceReferenceId, institutionId);
            if (review.getStatus() == QualityProgrammeReviewStatus.CLOSED) {
                throw new IllegalArgumentException("An improvement action cannot be attached to a closed review");
            }
            reviewId = review.getId();
            if (sourceDescription.isBlank()) {
                sourceDescription = review.getRecommendations().isBlank()
                    ? review.getAreasForImprovement() : review.getRecommendations();
            }
            sourceDescription = cleanRequired(sourceDescription);
        } else if ("ACCREDITATION_RECOMMENDATION".equals(sourceType)) {
            if (sourceReferenceId == null || reviewId != null) {
                throw new IllegalArgumentException("An accreditation record is required for this recommendation");
            }
            ProgrammeAccreditation accreditation = accreditations
                .findByIdAndInstitutionId(sourceReferenceId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Accreditation record not found"));
            if (sourceDescription.isBlank()) sourceDescription = accreditation.getRecommendations();
            sourceDescription = cleanRequired(sourceDescription);
        } else {
            throw new IllegalArgumentException("Unsupported improvement-action source type");
        }
        QualityImprovementAction action = new QualityImprovementAction(reviewId, sourceType,
            sourceReferenceId, sourceDescription,
            cleanRequired(request.title()), cleanRequired(request.description()), request.ownerStaffId(),
            request.dueOn(), request.priority(), actorId);
        action.assignInstitutionId(institutionId);
        actions.save(action);
        audit.record(actorId, "CREATE", "QUALITY_IMPROVEMENT_ACTION", action.getId().toString(),
            "Quality improvement action created");
        return improvementActionResponse(action, institutionId);
    }

    @Transactional
    public QualityDtos.ImprovementActionResponse updateImprovementAction(
        UUID actionId, QualityDtos.ImprovementActionUpdateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityImprovementAction action = actions.findByIdAndInstitutionIdForUpdate(actionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Improvement action not found"));
        validateStaff(request.ownerStaffId(), institutionId);
        action.update(cleanRequired(request.title()), cleanRequired(request.description()),
            request.ownerStaffId(), request.dueOn(), request.priority());
        audit.record(actorId, "UPDATE", "QUALITY_IMPROVEMENT_ACTION", actionId.toString(),
            "Quality improvement action details updated");
        return improvementActionResponse(action, institutionId);
    }

    @Transactional
    public QualityDtos.ImprovementActionResponse updateActionProgress(
        UUID actionId, QualityDtos.ActionProgressRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityImprovementAction action = actions.findByIdAndInstitutionIdForUpdate(actionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Improvement action not found"));
        action.updateProgress(request.status(), cleanRequired(request.progressNote()),
            clean(request.evidenceReference()));
        audit.record(actorId, "PROGRESS_" + request.status().name(), "QUALITY_IMPROVEMENT_ACTION",
            actionId.toString(), "Quality improvement progress recorded");
        return improvementActionResponse(action, institutionId);
    }

    @Transactional
    public QualityDtos.ImprovementActionResponse verifyImprovementAction(
        UUID actionId, QualityDtos.ActionVerificationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityImprovementAction action = actions.findByIdAndInstitutionIdForUpdate(actionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Improvement action not found"));
        if (action.getOwnerStaffId().equals(actorId) || action.getCreatedBy().equals(actorId)) {
            throw new IllegalArgumentException("An improvement action cannot be verified by its owner or creator");
        }
        action.verify(Boolean.TRUE.equals(request.approved()), cleanRequired(request.note()), actorId);
        audit.record(actorId, Boolean.TRUE.equals(request.approved()) ? "VERIFY" : "RETURN_FOR_REVISION",
            "QUALITY_IMPROVEMENT_ACTION", actionId.toString(), "Improvement action verification recorded");
        return improvementActionResponse(action, institutionId);
    }

    @Transactional
    public QualityDtos.ImprovementActionResponse cancelImprovementAction(UUID actionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        QualityImprovementAction action = actions.findByIdAndInstitutionIdForUpdate(actionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Improvement action not found"));
        action.cancel();
        audit.record(actorId, "CANCEL", "QUALITY_IMPROVEMENT_ACTION", actionId.toString(),
            "Improvement action cancelled");
        return improvementActionResponse(action, institutionId);
    }

    private void validateSurveyWindow(LocalDate opensOn, LocalDate closesOn) {
        if (closesOn.isBefore(opensOn)) {
            throw new IllegalArgumentException("Survey close date must be on or after its open date");
        }
        if (closesOn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Survey close date cannot be in the past");
        }
    }

    private void validateSurveyTarget(QualitySurveyType type, UUID offeringId, UUID programmeId,
                                      UUID institutionId) {
        if (type == QualitySurveyType.COURSE_EVALUATION) {
            if (offeringId == null || programmeId != null) {
                throw new IllegalArgumentException("Course evaluations require a course offering and cannot target a separate programme");
            }
            offerings.findByIdAndInstitutionId(offeringId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
            return;
        }
        if (offeringId != null) {
            throw new IllegalArgumentException("Only course evaluations can target a course offering");
        }
        if (programmeId != null) {
            programmes.findByIdAndInstitutionId(programmeId, institutionId)
                .filter(Programme::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Active programme not found"));
        }
    }

    private void replaceQuestions(QualitySurvey survey, List<QualityDtos.QuestionRequest> questionRequests,
                                  UUID institutionId) {
        if (questionRequests == null || questionRequests.isEmpty() || questionRequests.size() > 20) {
            throw new IllegalArgumentException("A survey must contain between 1 and 20 questions");
        }
        questions.deleteAllByInstitutionIdAndSurveyId(institutionId, survey.getId());
        List<QualitySurveyQuestion> rows = new ArrayList<>();
        for (int index = 0; index < questionRequests.size(); index++) {
            QualityDtos.QuestionRequest request = questionRequests.get(index);
            QualitySurveyQuestion question = new QualitySurveyQuestion(survey.getId(), index + 1,
                cleanRequired(request.prompt()), request.type());
            question.assignInstitutionId(institutionId);
            rows.add(question);
        }
        questions.saveAll(rows);
    }

    private QualityDtos.SurveyResponse surveyResponse(QualitySurvey survey, UUID institutionId) {
        CourseOffering offering = survey.getCourseOfferingId() == null ? null
            : offerings.findByIdAndInstitutionId(survey.getCourseOfferingId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Survey course offering is missing"));
        CourseUnit course = offering == null ? null
            : courseUnits.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Survey course unit is missing"));
        AcademicPeriod period = offering == null ? null
            : periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Survey academic period is missing"));
        Programme programme = survey.getProgrammeId() != null
            ? programmes.findByIdAndInstitutionId(survey.getProgrammeId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Survey programme is missing"))
            : offering == null ? null : programmes.findByIdAndInstitutionId(offering.getProgrammeId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Survey programme is missing"));
        long responseCount = responses.countByInstitutionIdAndSurveyId(institutionId, survey.getId());
        long eligibleCount = survey.getSurveyType() == QualitySurveyType.COURSE_EVALUATION
            ? registrations.countByInstitutionIdAndOfferingIdAndStatus(
                institutionId, survey.getCourseOfferingId(), RegistrationStatus.REGISTERED) : 0;
        int responseRate = eligibleCount == 0 ? 0
            : (int) Math.round((responseCount * 100.0) / eligibleCount);
        return new QualityDtos.SurveyResponse(survey.getId(), survey.getTitle(), survey.getDescription(),
            survey.getSurveyType(), survey.getCourseOfferingId(), course == null ? null : course.getCode(),
            course == null ? null : course.getTitle(), period == null ? null : period.getAcademicYear(),
            period == null ? null : period.getSemester().name(), programme == null ? null : programme.getId(),
            programme == null ? null : programme.getName(), survey.getOpensOn(), survey.getClosesOn(),
            survey.getStatus(), questions.findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(
                institutionId, survey.getId()).size(), responseCount, eligibleCount, responseRate,
            survey.getOpenedAt(), survey.getPublishedAt(), survey.getClosedAt(),
            survey.getCreatedAt(), survey.getUpdatedAt(),
            questionResponseList(survey, institutionId));
    }

    private QualityDtos.StudentSurveyResponse studentSurveyResponse(QualitySurvey survey, Student student,
                                                                    UUID institutionId) {
        return new QualityDtos.StudentSurveyResponse(survey.getId(), survey.getTitle(), survey.getDescription(),
            survey.getSurveyType(), courseCode(survey, institutionId), courseTitle(survey, institutionId),
            academicYear(survey, institutionId), semester(survey, institutionId), survey.getClosesOn(),
            responses.existsByInstitutionIdAndSurveyIdAndStudentId(institutionId, survey.getId(), student.getId()),
            questionResponseList(survey, institutionId));
    }

    private List<QualityDtos.QuestionResponse> questionResponseList(QualitySurvey survey, UUID institutionId) {
        return questions.findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(institutionId, survey.getId())
            .stream().map(question -> new QualityDtos.QuestionResponse(question.getId(),
                question.getSortOrder(), question.getPrompt(), question.getQuestionType())).toList();
    }

    private boolean eligible(Student student, QualitySurvey survey, UUID institutionId) {
        if (survey.getProgrammeId() != null && !survey.getProgrammeId().equals(student.getProgrammeId())) {
            return false;
        }
        return switch (survey.getSurveyType()) {
            case COURSE_EVALUATION -> registrations.existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
                institutionId, student.getId(), survey.getCourseOfferingId(), RegistrationStatus.REGISTERED);
            case STUDENT_SURVEY -> student.getStatus() == StudentStatus.ACTIVE
                || student.getStatus() == StudentStatus.GRADUATING;
            case TRACER_STUDY -> student.getStatus() == StudentStatus.GRADUATED;
        };
    }

    private QualityDtos.ProgrammeReviewResponse programmeReviewResponse(
        QualityProgrammeReview review, UUID institutionId) {
        Programme programme = programmes.findByIdAndInstitutionId(review.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Programme review programme is missing"));
        StaffProfile lead = validateStaff(review.getLeadStaffId(), institutionId);
        UserAccount leadAccount = account(lead.getAccountId(), institutionId);
        return new QualityDtos.ProgrammeReviewResponse(review.getId(), programme.getId(), programme.getCode(),
            programme.getName(), review.getAcademicYear(), review.getTitle(), review.getDueOn(),
            review.getLeadStaffId(), leadAccount.getFirstName() + " " + leadAccount.getLastName(),
            review.getStatus(), review.getSelfStudySummary(), review.getStrengths(),
            review.getAreasForImprovement(), review.getRecommendations(), review.getDecisionNote(),
            evidence.countByInstitutionIdAndReviewId(institutionId, review.getId()),
            actions.findAllByInstitutionIdAndReviewIdOrderByDueOnAsc(institutionId, review.getId()).size(),
            review.getCreatedBy(), review.getReviewedBy(), review.getSubmittedAt(), review.getReviewedAt(),
            review.getCreatedAt(), review.getUpdatedAt());
    }

    private QualityDtos.EvidenceResponse evidenceResponse(QualityReviewEvidence row) {
        return new QualityDtos.EvidenceResponse(row.getId(), row.getReviewId(), row.getTitle(),
            row.getDescription(), row.getEvidenceReference(), row.getAddedBy(), row.getCreatedAt());
    }

    private QualityDtos.ImprovementActionResponse improvementActionResponse(
        QualityImprovementAction action, UUID institutionId) {
        StaffProfile owner = validateStaff(action.getOwnerStaffId(), institutionId);
        UserAccount ownerAccount = account(owner.getAccountId(), institutionId);
        String reviewTitle = action.getReviewId() == null ? null
            : requireReview(action.getReviewId(), institutionId).getTitle();
        return new QualityDtos.ImprovementActionResponse(action.getId(), action.getReviewId(), reviewTitle,
            action.getSourceType(), action.getSourceReferenceId(), action.getSourceDescription(),
            action.getTitle(), action.getDescription(), action.getOwnerStaffId(), owner.getEmployeeNumber(),
            ownerAccount.getFirstName() + " " + ownerAccount.getLastName(), action.getDueOn(),
            action.getPriority(), action.getStatus(), action.getProgressNote(), action.getEvidenceReference(),
            action.getVerificationNote(),
            action.getCreatedBy(), action.getVerifiedBy(), action.getVerifiedAt(), action.getCreatedAt(),
            action.getUpdatedAt());
    }

    private QualityDtos.CourseOfferingOption courseOfferingOption(CourseOffering offering, UUID institutionId) {
        CourseUnit course = courseUnits.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Course offering course unit is missing"));
        Programme programme = programmes.findByIdAndInstitutionId(offering.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Course offering programme is missing"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Course offering academic period is missing"));
        return new QualityDtos.CourseOfferingOption(offering.getId(), course.getCode(), course.getTitle(),
            programme.getId(), programme.getName(), period.getAcademicYear(), period.getSemester().name(),
            offering.getCohort());
    }

    private String courseCode(QualitySurvey survey, UUID institutionId) {
        if (survey.getCourseOfferingId() == null) return null;
        CourseOffering offering = offerings.findByIdAndInstitutionId(survey.getCourseOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course offering is missing"));
        return courseUnits.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course unit is missing")).getCode();
    }

    private String courseTitle(QualitySurvey survey, UUID institutionId) {
        if (survey.getCourseOfferingId() == null) return null;
        CourseOffering offering = offerings.findByIdAndInstitutionId(survey.getCourseOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course offering is missing"));
        return courseUnits.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course unit is missing")).getTitle();
    }

    private String academicYear(QualitySurvey survey, UUID institutionId) {
        if (survey.getCourseOfferingId() == null) return null;
        CourseOffering offering = offerings.findByIdAndInstitutionId(survey.getCourseOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course offering is missing"));
        return periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey academic period is missing")).getAcademicYear();
    }

    private String semester(QualitySurvey survey, UUID institutionId) {
        if (survey.getCourseOfferingId() == null) return null;
        CourseOffering offering = offerings.findByIdAndInstitutionId(survey.getCourseOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey course offering is missing"));
        return periods.findByIdAndInstitutionId(offering.getAcademicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Survey academic period is missing"))
            .getSemester().name();
    }

    private QualityProgrammeReview requireReview(UUID reviewId, UUID institutionId) {
        return reviews.findByIdAndInstitutionId(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
    }

    private QualityProgrammeReview requireReviewForUpdate(UUID reviewId, UUID institutionId) {
        return reviews.findByIdAndInstitutionIdForUpdate(reviewId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme review not found"));
    }

    private StaffProfile validateStaff(UUID accountId, UUID institutionId) {
        StaffProfile profile = staffProfiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Active staff owner not found"));
        if (profile.getEmploymentStatus() != StaffEmploymentStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active staff can lead reviews or own improvement actions");
        }
        UserAccount account = account(profile.getAccountId(), institutionId);
        if (!account.isActive()) {
            throw new IllegalArgumentException("Staff account is inactive");
        }
        return profile;
    }

    private UserAccount account(UUID accountId, UUID institutionId) {
        return accounts.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Staff account is missing"));
    }

    private boolean isFinal(QualityActionStatus status) {
        return status == QualityActionStatus.VERIFIED || status == QualityActionStatus.CANCELLED;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private String cleanRequired(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Required quality assurance field is missing");
        }
        return value.trim();
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated account is required");
    }
}
