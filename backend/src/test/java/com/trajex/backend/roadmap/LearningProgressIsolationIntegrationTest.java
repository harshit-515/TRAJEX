package com.trajex.backend.roadmap;

import com.trajex.backend.progress.ProgressService;

import com.trajex.backend.skillgap.SkillGapService;
import com.trajex.backend.skillgap.SkillGapAnalysisResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.trajex.backend.assessment.AssessmentAnswerRequest;
import com.trajex.backend.assessment.AssessmentService;
import com.trajex.backend.assessment.SubmitAssessmentRequest;
import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class LearningProgressIsolationIntegrationTest {

    // ==================================================
    // 1. Test dependencies
    // ==================================================

    @Autowired
    private SkillGapService skillGapService;

    @Autowired
    private AssessmentService assessmentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    // ==================================================
    // 2. Temporary test data
    // ==================================================

    private User studentA;

    private User studentB;

    private Long assessmentA;

    private Long assessmentB;

    private Long roleId;

    private String passwordHash;

    // ==================================================
    // 3. Prepare test environment
    // ==================================================

    @BeforeEach
    void setUp() {

        roleId = jdbc.queryForObject(
                """
                SELECT id
                FROM job_roles
                WHERE code = 'frontend'
                """,
                Long.class
        );

        assertNotNull(roleId);

        passwordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );

        studentA = createStudent("A");

        studentB = createStudent("B");

        assertNotEquals(
                studentA.getId(),
                studentB.getId()
        );

        // Start separate assessments

        assessmentA = assessmentService
                .startAssessment(studentA.getId())
                .assessmentId();

        assessmentB = assessmentService
                .startAssessment(studentB.getId())
                .assessmentId();

        entityManager.flush();

        assertNotNull(assessmentA);

        assertNotNull(assessmentB);

        assertNotEquals(
                assessmentA,
                assessmentB
        );

        // Student A receives a zero score

        assessmentService.submitAssessment(
                studentA.getId(),
                assessmentA,
                createSubmission(assessmentA, false)
        );

        // Student B receives a zero score

        assessmentService.submitAssessment(
                studentB.getId(),
                assessmentB,
                createSubmission(assessmentB, false)
        );

        entityManager.flush();

        entityManager.clear();
    }

    // ==================================================
    // 4. Create temporary student
    // ==================================================

    private User createStudent(String identifier) {

        JobRole targetRole = entityManager.find(
                JobRole.class,
                roleId
        );

        assertNotNull(targetRole);

        User student = new User(
                "Progress Student " + identifier,
                "progress-test-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        student.setTargetJobRole(targetRole);

        return userRepository.saveAndFlush(student);
    }

    // ==================================================
    // 5. Generate assessment answers
    // ==================================================

    private SubmitAssessmentRequest createSubmission(
            Long assessmentId,
            boolean correct) {

        List<AssessmentAnswerRequest> answers =
                jdbc.query(
                        """
                        SELECT
                            aq.id AS assignment_id,
                            MIN(qo.id) AS option_id
                        FROM assessment_questions aq
                        JOIN question_options qo
                            ON qo.question_id = aq.question_id
                        WHERE aq.assessment_id = ?
                          AND qo.is_correct = ?
                        GROUP BY aq.id
                        ORDER BY aq.id
                        """,
                        (rs, row) ->
                                new AssessmentAnswerRequest(
                                        rs.getLong("assignment_id"),
                                        rs.getLong("option_id")
                                ),
                        assessmentId,
                        correct
                );

        assertEquals(
                30,
                answers.size()
        );

        return new SubmitAssessmentRequest(answers);
    }

    // ==================================================
    // 6. Retrieve latest analysis
    // ==================================================

    private SkillGapAnalysisResponse latestAnalysis(
            User student) {

        return skillGapService.getLatestSkillGapAnalysis(
                student.getId()
        );
    }

    // ==================================================
    // 7. Numeric comparison helper
    // ==================================================

    private double numericValue(Object value) {

        assertNotNull(value);

        return Double.parseDouble(
                value.toString()
        );
    }

    // ==================================================

    // ==================================================


    // ==================================================
    // 8. Roadmap test dependencies
    // ==================================================

    @Autowired
    private RoadmapService roadmapService;

    @Autowired
    private RoadmapRepository roadmapRepository;

    @Autowired
    private RoadmapStepRepository roadmapStepRepository;

    // ==================================================
    // 9. Generate student roadmaps
    // ==================================================

    private void generateRoadmaps() {

        roadmapService.generateRoadmap(
                studentA.getId()
        );

        roadmapService.generateRoadmap(
                studentB.getId()
        );

        entityManager.flush();

        entityManager.clear();
    }

    // ==================================================
    // 10. Retrieve roadmap by assessment
    // ==================================================

    private Roadmap findRoadmap(Long assessmentId) {

        return roadmapRepository
                .findByAssessment_Id(assessmentId)
                .orElseThrow(
                        () -> new AssertionError(
                                "Expected roadmap was not generated"
                        )
                );
    }

    // ==================================================
    // 11. Retrieve roadmap steps
    // ==================================================

    private List<RoadmapStep> findSteps(
            Long roadmapId) {

        return roadmapStepRepository
                .findByRoadmap_IdOrderByStepOrderAsc(
                        roadmapId
                );
    }

    // ==================================================
    // 12. Read response properties
    // ==================================================

    private Object readProperty(
            Object response,
            String... names) {

        for (String name : names) {

            try {

                return response.getClass()
                        .getMethod(name)
                        .invoke(response);

            } catch (NoSuchMethodException ignored) {

                // Try the next supported property name

            } catch (ReflectiveOperationException ex) {

                throw new AssertionError(
                        "Unable to read response property: " + name,
                        ex
                );
            }
        }

        throw new AssertionError(
                "Expected response property missing: "
                        + String.join(", ", names)
        );
    }

    // ==================================================
    // 13. Extract roadmap ID
    // ==================================================

    private Long responseRoadmapId(Object response) {

        Object value = readProperty(
                response,
                "roadmapId",
                "id",
                "getRoadmapId",
                "getId"
        );

        assertNotNull(value);

        return ((Number) value).longValue();
    }

    // ==================================================
    // 14. Count completed steps from database
    // ==================================================

    private long completedSteps(Long roadmapId) {

        entityManager.flush();

        return entityManager.createQuery(
                """
                SELECT COUNT(rs)
                FROM RoadmapStep rs
                WHERE rs.roadmap.id = :roadmapId
                  AND rs.status = :status
                """,
                Long.class
        )
        .setParameter("roadmapId", roadmapId)
        .setParameter(
                "status",
                RoadmapStep.StepStatus.COMPLETED
        )
        .getSingleResult();
    }

    // ==================================================

    // ==================================================



    // ==================================================
    // 15. Progress service
    // ==================================================

    @Autowired
    private ProgressService progressService;

    // ==================================================
    // 16. Retrieve first learning step
    // ==================================================

    private Long firstLearningStep(Long assessmentId) {

        Long roadmapId =
                findRoadmap(assessmentId).getId();

        return findSteps(roadmapId)
                .stream()
                .filter(step -> step.getSkill() != null)
                .findFirst()
                .orElseThrow()
                .getId();
    }

    // ==================================================
    // 17. Retrieve persisted step status
    // ==================================================

    private String learningStatus(Long stepId) {

        entityManager.flush();

        return jdbc.queryForObject(
                """
                SELECT status
                FROM roadmap_steps
                WHERE id = ?
                """,
                String.class,
                stepId
        );
    }

    // ==================================================
    // 18. Retrieve persisted step snapshot
    // ==================================================

    private String stepSnapshot(Long stepId) {

        entityManager.flush();

        return jdbc.queryForObject(
                """
                SELECT to_jsonb(rs)::text
                FROM roadmap_steps rs
                WHERE rs.id = ?
                """,
                String.class,
                stepId
        );
    }

    // ==================================================
    // 19. Start learning
    // ==================================================

    private void startLearning(
            Long userId,
            Long stepId) {

        progressService.startStep(
                userId,
                stepId
        );

        entityManager.flush();
        entityManager.clear();
    }

    // ==================================================
    // 20. Complete learning
    // ==================================================

    private void finishLearning(
            Long userId,
            Long stepId) {

        progressService.completeStep(
                userId,
                stepId
        );

        entityManager.flush();
        entityManager.clear();
    }

    // ==================================================
    // 21. Verify ownership rejection
    // ==================================================

    private void assertOwnershipRejected(
            ResponseStatusException exception) {

        int status = exception.getStatusCode().value();

        assertTrue(
                status == 403 || status == 404,
                "Expected HTTP 403 or 404, received " + status
        );
    }

    // ==================================================
    // 22. Read reported completion count
    // ==================================================

    private long reportedCompletedSteps(User student) {

        var history = roadmapService.getRoadmapHistory(
                student.getId()
        );

        assertEquals(1, history.size());

        Number completed = (Number) readProperty(
                history.get(0),
                "completedSteps",
                "completedStepCount",
                "getCompletedSteps"
        );

        return completed.longValue();
    }

    // ==================================================
    // TEST 1 - Start own learning step
    // ==================================================

    @Test
    void studentCanStartOwnLearningStep() {

        generateRoadmaps();

        Long stepA = firstLearningStep(assessmentA);

        Long stepB = firstLearningStep(assessmentB);

        String beforeB = stepSnapshot(stepB);

        startLearning(studentA.getId(), stepA);

        assertEquals(
                "IN_PROGRESS",
                learningStatus(stepA)
        );

        assertEquals(
                beforeB,
                stepSnapshot(stepB)
        );

        assertNotNull(
                progressService.getStepProgress(
                        studentA.getId(),
                        stepA
                )
        );
    }

    // ==================================================
    // TEST 2 - Complete own learning step
    // ==================================================

    @Test
    void studentCanCompleteOwnLearningStep() {

        generateRoadmaps();

        Long stepA = firstLearningStep(assessmentA);

        Long stepB = firstLearningStep(assessmentB);

        String beforeB = stepSnapshot(stepB);

        startLearning(studentA.getId(), stepA);

        finishLearning(studentA.getId(), stepA);

        assertEquals(
                "COMPLETED",
                learningStatus(stepA)
        );

        assertEquals(
                beforeB,
                stepSnapshot(stepB)
        );

        assertEquals(
                1L,
                completedSteps(
                        findRoadmap(assessmentA).getId()
                )
        );

        assertEquals(
                0L,
                completedSteps(
                        findRoadmap(assessmentB).getId()
                )
        );
    }

    // ==================================================
    // TEST 3 - Reject unauthorized start
    // ==================================================

    @Test
    void studentCannotStartAnotherStudentsStep() {

        generateRoadmaps();

        Long stepB = firstLearningStep(assessmentB);

        String before = stepSnapshot(stepB);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.startStep(
                                studentA.getId(),
                                stepB
                        )
                );

        assertOwnershipRejected(exception);

        assertEquals(
                before,
                stepSnapshot(stepB)
        );
    }

    // ==================================================
    // TEST 4 - Reject unauthorized completion
    // ==================================================

    @Test
    void studentCannotCompleteAnotherStudentsStep() {

        generateRoadmaps();

        Long stepB = firstLearningStep(assessmentB);

        startLearning(studentB.getId(), stepB);

        String before = stepSnapshot(stepB);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.completeStep(
                                studentA.getId(),
                                stepB
                        )
                );

        assertOwnershipRejected(exception);

        assertEquals(
                before,
                stepSnapshot(stepB)
        );

        assertEquals(
                "IN_PROGRESS",
                learningStatus(stepB)
        );
    }

    // ==================================================
    // TEST 5 - Step progress ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsStepProgress() {

        generateRoadmaps();

        Long stepA = firstLearningStep(assessmentA);

        startLearning(studentA.getId(), stepA);

        assertNotNull(
                progressService.getStepProgress(
                        studentA.getId(),
                        stepA
                )
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.getStepProgress(
                                studentB.getId(),
                                stepA
                        )
                );

        assertOwnershipRejected(exception);
    }

    // ==================================================
    // TEST 6 - Roadmap progress ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsRoadmapProgress() {

        generateRoadmaps();

        Long roadmapB =
                findRoadmap(assessmentB).getId();

        assertNotNull(
                progressService.getRoadmapProgress(
                        studentB.getId(),
                        roadmapB
                )
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.getRoadmapProgress(
                                studentA.getId(),
                                roadmapB
                        )
                );

        assertOwnershipRejected(exception);
    }

    // ==================================================
    // TEST 7 - All learning steps ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsProgressList() {

        generateRoadmaps();

        Long roadmapA =
                findRoadmap(assessmentA).getId();

        var ownSteps =
                progressService.getAllStepProgress(
                        studentA.getId(),
                        roadmapA
                );

        assertNotNull(ownSteps);

        assertFalse(ownSteps.isEmpty());

        assertEquals(
                findSteps(roadmapA).size(),
                ownSteps.size()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.getAllStepProgress(
                                studentB.getId(),
                                roadmapA
                        )
                );

        assertOwnershipRejected(exception);
    }

    // ==================================================
    // TEST 8 - Next learning step ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsNextStep() {

        generateRoadmaps();

        Long roadmapB =
                findRoadmap(assessmentB).getId();

        assertNotNull(
                progressService.getNextStep(
                        studentB.getId(),
                        roadmapB
                )
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> progressService.getNextStep(
                                studentA.getId(),
                                roadmapB
                        )
                );

        assertOwnershipRejected(exception);
    }

    // ==================================================
    // TEST 9 - Learning progress timestamps
    // ==================================================

    @Test
    void learningTimestampsRemainConsistent() {

        generateRoadmaps();

        Long stepA = firstLearningStep(assessmentA);

        startLearning(studentA.getId(), stepA);

        Boolean validStart = jdbc.queryForObject(
                """
                SELECT started_at IS NOT NULL
                   AND completed_at IS NULL
                FROM roadmap_steps
                WHERE id = ?
                """,
                Boolean.class,
                stepA
        );

        assertEquals(Boolean.TRUE, validStart);

        finishLearning(studentA.getId(), stepA);

        Boolean validCompletion = jdbc.queryForObject(
                """
                SELECT started_at IS NOT NULL
                   AND completed_at IS NOT NULL
                   AND completed_at >= started_at
                FROM roadmap_steps
                WHERE id = ?
                """,
                Boolean.class,
                stepA
        );

        assertEquals(Boolean.TRUE, validCompletion);

        assertEquals(
                "COMPLETED",
                learningStatus(stepA)
        );
    }

    // ==================================================
    // TEST 10 - Progress reporting isolation
    // ==================================================

    @Test
    void learningProgressReportsRemainIsolated() {

        generateRoadmaps();

        Long stepA = firstLearningStep(assessmentA);

        Long stepB = firstLearningStep(assessmentB);

        Long roadmapA =
                findRoadmap(assessmentA).getId();

        Long roadmapB =
                findRoadmap(assessmentB).getId();

        assertEquals(0L, reportedCompletedSteps(studentA));

        assertEquals(0L, reportedCompletedSteps(studentB));

        startLearning(studentA.getId(), stepA);

        finishLearning(studentA.getId(), stepA);

        assertEquals(1L, reportedCompletedSteps(studentA));

        assertEquals(0L, reportedCompletedSteps(studentB));

        assertEquals(1L, completedSteps(roadmapA));

        assertEquals(0L, completedSteps(roadmapB));

        var currentA = progressService.getCurrentProgress(
                studentA.getId()
        );

        var currentB = progressService.getCurrentProgress(
                studentB.getId()
        );

        assertNotNull(currentA);

        assertNotNull(currentB);

        assertEquals(
                roadmapA,
                responseRoadmapId(currentA)
        );

        assertEquals(
                roadmapB,
                responseRoadmapId(currentB)
        );

        String completedA = stepSnapshot(stepA);

        startLearning(studentB.getId(), stepB);

        finishLearning(studentB.getId(), stepB);

        assertEquals(
                completedA,
                stepSnapshot(stepA)
        );

        assertEquals(1L, reportedCompletedSteps(studentA));

        assertEquals(1L, reportedCompletedSteps(studentB));
    }
}