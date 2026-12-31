package com.server.TIMS.academic.application;

import com.server.TIMS.academic.api.AcademicDtos;
import com.server.TIMS.academic.domain.*;
import com.server.TIMS.academic.repository.*;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.domain.CourseResult;
import com.server.TIMS.examinations.domain.ResultStatus;
import com.server.TIMS.examinations.repository.CourseResultRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.studentworkflows.domain.StudentCreditExemption;
import com.server.TIMS.studentworkflows.repository.StudentCreditExemptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class AcademicPolicyService {
    private final CurriculumVersionRepository curricula;
    private final CurriculumItemRepository curriculumItems;
    private final CoursePrerequisiteRepository prerequisites;
    private final CourseUnitRepository courses;
    private final ProgrammeRepository programmes;
    private final GradingScaleRepository gradingScales;
    private final GradeBandRepository gradeBands;
    private final AuditService auditService;
    private final StudentRepository students;
    private final CourseOfferingRepository offerings;
    private final CourseResultRepository results;
    private final StudentCreditExemptionRepository creditExemptions;

    public AcademicPolicyService(CurriculumVersionRepository curricula, CurriculumItemRepository curriculumItems,
                                 CoursePrerequisiteRepository prerequisites, CourseUnitRepository courses,
                                 ProgrammeRepository programmes, GradingScaleRepository gradingScales,
                                 GradeBandRepository gradeBands, AuditService auditService,
                                 StudentRepository students, CourseOfferingRepository offerings,
                                 CourseResultRepository results,
                                 StudentCreditExemptionRepository creditExemptions) {
        this.curricula = curricula;
        this.curriculumItems = curriculumItems;
        this.prerequisites = prerequisites;
        this.courses = courses;
        this.programmes = programmes;
        this.gradingScales = gradingScales;
        this.gradeBands = gradeBands;
        this.auditService = auditService;
        this.students = students;
        this.offerings = offerings;
        this.results = results;
        this.creditExemptions = creditExemptions;
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.CurriculumResponse> curricula() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return curricula.findAllByInstitutionId(institutionId).stream().map(row -> toCurriculum(row, institutionId)).toList();
    }

    @Transactional
    public AcademicDtos.CurriculumResponse createCurriculum(AcademicDtos.CreateCurriculumRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (curricula.existsByInstitutionIdAndCodeIgnoreCase(institutionId, request.code().trim())) {
            throw new IllegalArgumentException("Curriculum code is already in use");
        }
        Programme programme = programmes.findByIdAndInstitutionId(request.programmeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        if (!programme.isActive()) throw new IllegalArgumentException("Programme is inactive");
        if (request.items() == null || request.items().isEmpty()) throw new IllegalArgumentException("A curriculum must contain at least one course unit");
        if (request.items().stream().anyMatch(item -> item.yearLevel() > programme.getDurationYears())) {
            throw new IllegalArgumentException("Curriculum year cannot exceed the programme duration");
        }

        CurriculumVersion curriculum = new CurriculumVersion(request.programmeId(), request.code().trim(),
            request.name().trim(), request.academicYear().trim());
        curriculum.assignInstitutionId(institutionId);
        curricula.save(curriculum);

        Set<UUID> seen = new HashSet<>();
        for (AcademicDtos.CurriculumItemRequest item : request.items()) {
            if (!seen.add(item.courseUnitId())) throw new IllegalArgumentException("A course unit cannot appear twice in a curriculum");
            CourseUnit course = courses.findByIdAndInstitutionId(item.courseUnitId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
            if (!course.isActive()) throw new IllegalArgumentException("Course unit is inactive");
            if (!course.getProgrammeId().equals(request.programmeId())) throw new IllegalArgumentException("Course unit belongs to another programme");
            CurriculumItem row = new CurriculumItem(curriculum.getId(), course.getId(), item.yearLevel(), item.semester(), item.requirementType());
            row.assignInstitutionId(institutionId);
            curriculumItems.save(row);
        }
        auditService.record(null, "CREATE", "CURRICULUM", curriculum.getId().toString(), "Curriculum created");
        return toCurriculum(curriculum, institutionId);
    }

    @Transactional
    public AcademicDtos.CurriculumResponse publishCurriculum(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CurriculumVersion curriculum = curricula.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Curriculum not found"));
        if (curriculumItems.findAllByInstitutionIdAndCurriculumId(institutionId, id).isEmpty()) {
            throw new IllegalArgumentException("Cannot publish an empty curriculum");
        }
        curriculum.publish();
        auditService.record(null, "PUBLISH", "CURRICULUM", id.toString(), "Curriculum published and locked");
        return toCurriculum(curriculum, institutionId);
    }

    @Transactional
    public AcademicDtos.CurriculumResponse archiveCurriculum(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CurriculumVersion curriculum = curricula.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Curriculum not found"));
        curriculum.archive();
        auditService.record(null, "ARCHIVE", "CURRICULUM", id.toString(), "Curriculum archived");
        return toCurriculum(curriculum, institutionId);
    }

    @Transactional
    public AcademicDtos.PrerequisiteResponse replacePrerequisites(UUID courseId, AcademicDtos.PrerequisiteRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseUnit course = courses.findByIdAndInstitutionId(courseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        Set<UUID> ids = new HashSet<>(request.prerequisiteCourseIds());
        if (ids.contains(courseId)) throw new IllegalArgumentException("A course cannot be its own prerequisite");
        for (UUID prerequisiteId : ids) {
            CourseUnit prerequisite = courses.findByIdAndInstitutionId(prerequisiteId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Prerequisite course unit not found"));
            if (!prerequisite.getProgrammeId().equals(course.getProgrammeId())) {
                throw new IllegalArgumentException("Prerequisites must belong to the same programme");
            }
        }
        prerequisites.deleteAllByInstitutionIdAndCourseUnitIdAndRelationshipType(
            institutionId, courseId, "PREREQUISITE");
        for (UUID prerequisiteId : ids) {
            CoursePrerequisite row = new CoursePrerequisite(courseId, prerequisiteId, "PREREQUISITE");
            row.assignInstitutionId(institutionId);
            prerequisites.save(row);
        }
        if (hasPrerequisiteCycle(institutionId, courseId, new HashSet<>(), new HashSet<>())) {
            throw new IllegalArgumentException("Prerequisite cycle detected");
        }
        auditService.record(null, "UPDATE", "COURSE_PREREQUISITES", courseId.toString(), "Course prerequisites updated");
        return prerequisiteResponse(institutionId, courseId);
    }

    @Transactional
    public AcademicDtos.CorequisiteResponse replaceCorequisites(UUID courseId, AcademicDtos.CorequisiteRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseUnit course = courses.findByIdAndInstitutionId(courseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        Set<UUID> ids = new HashSet<>(request.corequisiteCourseIds());
        if (ids.contains(courseId)) throw new IllegalArgumentException("A course cannot be its own co-requisite");
        for (UUID relatedId : ids) {
            CourseUnit related = courses.findByIdAndInstitutionId(relatedId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Co-requisite course unit not found"));
            if (!related.getProgrammeId().equals(course.getProgrammeId())) {
                throw new IllegalArgumentException("Co-requisites must belong to the same programme");
            }
        }
        prerequisites.deleteAllByInstitutionIdAndCourseUnitIdAndRelationshipType(
            institutionId, courseId, "COREQUISITE");
        for (UUID relatedId : ids) {
            CoursePrerequisite row = new CoursePrerequisite(courseId, relatedId, "COREQUISITE");
            row.assignInstitutionId(institutionId);
            prerequisites.save(row);
        }
        auditService.record(null, "UPDATE", "COURSE_COREQUISITES", courseId.toString(),
            "Course co-requisites updated");
        return corequisiteResponse(institutionId, courseId);
    }

    @Transactional(readOnly = true)
    public AcademicDtos.CorequisiteResponse corequisites(UUID courseId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        courses.findByIdAndInstitutionId(courseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        return corequisiteResponse(institutionId, courseId);
    }

    @Transactional(readOnly = true)
    public AcademicDtos.CurriculumAuditResponse degreeAudit(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        var student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        CurriculumVersion curriculum = curricula.findAllByInstitutionId(institutionId).stream()
            .filter(row -> row.getProgrammeId().equals(student.getProgrammeId())
                && row.getStatus() == CurriculumStatus.PUBLISHED)
            .max(Comparator.comparing(CurriculumVersion::getAcademicYear)
                .thenComparing(row -> row.getLockedAt() == null ? java.time.LocalDateTime.MIN : row.getLockedAt()))
            .orElseThrow(() -> new IllegalArgumentException("No published curriculum is available for the student's programme"));
        Map<UUID, Integer> earnedCreditByCourse = new HashMap<>();
        for (CourseResult result : results.findAllByInstitutionIdAndStudentIdAndStatus(
            institutionId, studentId, ResultStatus.PUBLISHED)) {
            offerings.findByIdAndInstitutionId(result.getOfferingId(), institutionId)
                .ifPresent(offering -> {
                        if (result.isPassStatus()) {
                            courses.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
                                .ifPresent(course -> earnedCreditByCourse.merge(course.getId(), course.getCreditUnits(), Math::max));
                        }
                    });
        }
        Map<UUID, Integer> exemptedCredits = new HashMap<>();
        for (StudentCreditExemption exemption : creditExemptions.findAllByInstitutionIdAndStudentId(
                institutionId, studentId)) {
                if (exemption.getProgrammeId().equals(student.getProgrammeId())) {
                    exemptedCredits.merge(exemption.getCourseUnitId(), exemption.getCreditsAwarded(), Integer::sum);
                    earnedCreditByCourse.merge(exemption.getCourseUnitId(), exemption.getCreditsAwarded(), Math::max);
                }
        }
        int requiredCredits = 0, completedRequired = 0, electiveCredits = 0, completedElective = 0;
        List<String> outstanding = new ArrayList<>();
        int auditedCredits = 0;
        for (CurriculumItem item : curriculumItems.findAllByInstitutionIdAndCurriculumId(institutionId, curriculum.getId())) {
            CourseUnit course = courses.findByIdAndInstitutionId(item.getCourseUnitId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("Curriculum course is unavailable"));
            int earned = Math.min(course.getCreditUnits(), earnedCreditByCourse.getOrDefault(course.getId(), 0));
            boolean passed = earned >= course.getCreditUnits();
            auditedCredits += Math.min(course.getCreditUnits(), exemptedCredits.getOrDefault(course.getId(), 0));
            if (item.getRequirementType() == CurriculumRequirementType.ELECTIVE) {
                electiveCredits += course.getCreditUnits();
                completedElective += earned;
            } else {
                requiredCredits += course.getCreditUnits();
                completedRequired += earned;
                if (!passed) outstanding.add(course.getCode());
            }
        }
        int remaining = Math.max(0, programmes.findByIdAndInstitutionId(student.getProgrammeId(), institutionId)
            .map(Programme::getTotalCredits).orElse(requiredCredits + electiveCredits)
            - completedRequired - completedElective);
        return new AcademicDtos.CurriculumAuditResponse(studentId, curriculum.getId(), curriculum.getCode(),
            requiredCredits, completedRequired, electiveCredits, completedElective, auditedCredits, auditedCredits, remaining,
            remaining == 0 && outstanding.isEmpty(), outstanding);
    }

    @Transactional(readOnly = true)
    public AcademicDtos.PrerequisiteResponse prerequisites(UUID courseId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        courses.findByIdAndInstitutionId(courseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        return prerequisiteResponse(institutionId, courseId);
    }

    private boolean hasPrerequisiteCycle(UUID institutionId, UUID courseId, Set<UUID> visiting, Set<UUID> visited) {
        if (!visiting.add(courseId)) return true;
        if (!visited.add(courseId)) { visiting.remove(courseId); return false; }
        for (CoursePrerequisite prerequisite : prerequisites.findAllByInstitutionIdAndCourseUnitId(institutionId, courseId)) {
            if (!"PREREQUISITE".equals(prerequisite.getRelationshipType())) continue;
            if (hasPrerequisiteCycle(institutionId, prerequisite.getPrerequisiteCourseId(), visiting, visited)) return true;
        }
        visiting.remove(courseId);
        return false;
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.GradingScaleResponse> gradingScales() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return gradingScales.findAllByInstitutionId(institutionId).stream().map(row -> toGradingScale(row, institutionId)).toList();
    }

    @Transactional
    public AcademicDtos.GradingScaleResponse createGradingScale(AcademicDtos.CreateGradingScaleRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (gradingScales.existsByInstitutionIdAndCodeIgnoreCase(institutionId, request.code().trim())) {
            throw new IllegalArgumentException("Grading scale code is already in use");
        }
        if (request.maximumScore().compareTo(request.minimumScore()) <= 0 ||
            request.passMark().compareTo(request.minimumScore()) < 0 ||
            request.passMark().compareTo(request.maximumScore()) > 0) {
            throw new IllegalArgumentException("Invalid grading score range");
        }
        if (request.bands() == null || request.bands().isEmpty()) throw new IllegalArgumentException("At least one grade band is required");

        GradingScale scale = new GradingScale(request.code().trim(), request.name().trim(), request.awardLevel().trim(),
            request.scaleType().trim(), request.minimumScore(), request.maximumScore(), request.passMark(), request.effectiveFrom());
        scale.assignInstitutionId(institutionId);
        gradingScales.save(scale);

        for (AcademicDtos.GradeBandRequest band : request.bands()) {
            if (band.maximumScore().compareTo(band.minimumScore()) < 0 ||
                band.minimumScore().compareTo(request.minimumScore()) < 0 ||
                band.maximumScore().compareTo(request.maximumScore()) > 0) {
                throw new IllegalArgumentException("Grade band is outside the configured score range");
            }
            GradeBand row = new GradeBand(scale.getId(), band.grade().trim(), band.minimumScore(),
                band.maximumScore(), band.gradePoints(), band.passGrade());
            row.assignInstitutionId(institutionId);
            gradeBands.save(row);
        }
        auditService.record(null, "CREATE", "GRADING_SCALE", scale.getId().toString(), "Grading scale created");
        return toGradingScale(scale, institutionId);
    }

    @Transactional
    public AcademicDtos.GradingScaleResponse updateGradingScale(UUID id, AcademicDtos.CreateGradingScaleRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GradingScale scale = gradingScales.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Grading scale not found"));
        if (request.maximumScore().compareTo(request.minimumScore()) <= 0 ||
            request.passMark().compareTo(request.minimumScore()) < 0 ||
            request.passMark().compareTo(request.maximumScore()) > 0) {
            throw new IllegalArgumentException("Invalid grading score range");
        }
        if (request.bands() == null || request.bands().isEmpty()) throw new IllegalArgumentException("At least one grade band is required");

        scale.setName(request.name().trim());
        scale.setAwardLevel(request.awardLevel().trim());
        scale.setScaleType(request.scaleType().trim());
        scale.setMinimumScore(request.minimumScore());
        scale.setMaximumScore(request.maximumScore());
        scale.setPassMark(request.passMark());
        scale.setEffectiveFrom(request.effectiveFrom());

        gradeBands.deleteAllByInstitutionIdAndGradingScaleId(institutionId, id);
        for (AcademicDtos.GradeBandRequest band : request.bands()) {
            if (band.maximumScore().compareTo(band.minimumScore()) < 0 ||
                band.minimumScore().compareTo(request.minimumScore()) < 0 ||
                band.maximumScore().compareTo(request.maximumScore()) > 0) {
                throw new IllegalArgumentException("Grade band is outside the configured score range");
            }
            GradeBand row = new GradeBand(id, band.grade().trim(), band.minimumScore(),
                band.maximumScore(), band.gradePoints(), band.passGrade());
            row.assignInstitutionId(institutionId);
            gradeBands.save(row);
        }
        auditService.record(null, "UPDATE", "GRADING_SCALE", id.toString(), "Grading scale updated");
        return toGradingScale(scale, institutionId);
    }

    @Transactional
    public AcademicDtos.GradingScaleResponse changeGradingScaleStatus(UUID id, boolean active) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GradingScale scale = gradingScales.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Grading scale not found"));
        scale.setActive(active);
        auditService.record(null, active ? "ACTIVATE" : "DEACTIVATE", "GRADING_SCALE", id.toString(),
            active ? "Grading scale activated" : "Grading scale deactivated");
        return toGradingScale(scale, institutionId);
    }

    private AcademicDtos.PrerequisiteResponse prerequisiteResponse(UUID institutionId, UUID courseId) {
        List<UUID> ids = prerequisites.findAllByInstitutionIdAndCourseUnitId(institutionId, courseId).stream()
            .filter(row -> "PREREQUISITE".equals(row.getRelationshipType()))
            .map(CoursePrerequisite::getPrerequisiteCourseId).toList();
        return new AcademicDtos.PrerequisiteResponse(courseId, ids);
    }

    private AcademicDtos.CorequisiteResponse corequisiteResponse(UUID institutionId, UUID courseId) {
        List<UUID> ids = prerequisites.findAllByInstitutionIdAndCourseUnitId(institutionId, courseId).stream()
            .filter(row -> "COREQUISITE".equals(row.getRelationshipType()))
            .map(CoursePrerequisite::getPrerequisiteCourseId).toList();
        return new AcademicDtos.CorequisiteResponse(courseId, ids);
    }

    private AcademicDtos.CurriculumResponse toCurriculum(CurriculumVersion curriculum, UUID institutionId) {
        Programme programme = programmes.findByIdAndInstitutionId(curriculum.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Programme not found"));
        List<AcademicDtos.CurriculumItemResponse> rows = curriculumItems
            .findAllByInstitutionIdAndCurriculumId(institutionId, curriculum.getId()).stream().map(item -> {
                CourseUnit course = courses.findByIdAndInstitutionId(item.getCourseUnitId(), institutionId)
                    .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
                return new AcademicDtos.CurriculumItemResponse(item.getId(), course.getId(), course.getCode(),
                    course.getTitle(), course.getCreditUnits(), item.getYearLevel(), item.getSemester(), item.getRequirementType());
            }).toList();
        int credits = rows.stream().mapToInt(AcademicDtos.CurriculumItemResponse::creditUnits).sum();
        return new AcademicDtos.CurriculumResponse(curriculum.getId(), curriculum.getCode(), curriculum.getName(),
            programme.getId(), programme.getCode(), programme.getName(), curriculum.getAcademicYear(),
            curriculum.getStatus(), curriculum.getLockedAt(), rows, credits);
    }

    private AcademicDtos.GradingScaleResponse toGradingScale(GradingScale scale, UUID institutionId) {
        List<AcademicDtos.GradeBandResponse> bands = gradeBands
            .findAllByInstitutionIdAndGradingScaleId(institutionId, scale.getId()).stream()
            .map(row -> new AcademicDtos.GradeBandResponse(row.getId(), row.getGrade(), row.getMinimumScore(),
                row.getMaximumScore(), row.getGradePoints(), row.isPassGrade())).toList();
        return new AcademicDtos.GradingScaleResponse(scale.getId(), scale.getCode(), scale.getName(),
            scale.getAwardLevel(), scale.getScaleType(), scale.getMinimumScore(), scale.getMaximumScore(),
            scale.getPassMark(), scale.getEffectiveFrom(), scale.getEffectiveTo(), scale.isActive(), bands);
    }
}
