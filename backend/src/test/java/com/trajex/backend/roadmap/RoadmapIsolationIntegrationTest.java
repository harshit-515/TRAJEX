package com.trajex.backend.roadmap;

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
class RoadmapIsolationIntegrationTest {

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

        // Student A receives a perfect score

        assessmentService.submitAssessment(
                studentA.getId(),
                assessmentA,
                createSubmission(assessmentA, true)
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
                "Roadmap Student " + identifier,
                "roadmap-test-" + UUID.randomUUID()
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
    // TEST 1 - Separate personalized roadmaps
    // ==================================================

    @Test
    void studentsReceiveSeparateRoadmaps() {

        generateRoadmaps();

        Roadmap roadmapA = findRoadmap(assessmentA);

        Roadmap roadmapB = findRoadmap(assessmentB);

        assertNotNull(roadmapA.getId());

        assertNotNull(roadmapB.getId());

        assertNotEquals(
                roadmapA.getId(),
                roadmapB.getId()
        );

        assertEquals(
                assessmentA,
                roadmapA.getAssessment().getId()
        );

        assertEquals(
                assessmentB,
                roadmapB.getAssessment().getId()
        );
    }

    // ==================================================
    // TEST 2 - Personalized learning step calculation
    // ==================================================

    @Test
    void roadmapStepsMatchIndividualSkillGaps() {

        generateRoadmaps();

        Roadmap roadmapA = findRoadmap(assessmentA);

        Roadmap roadmapB = findRoadmap(assessmentB);

        var stepsA = findSteps(roadmapA.getId());

        var stepsB = findSteps(roadmapB.getId());

        var gapsA = latestAnalysis(studentA).skillGaps();

        var gapsB = latestAnalysis(studentB).skillGaps();

        var expectedSkillsA = gapsA.stream()
                .filter(gap ->
                        gap.gapScore().signum() > 0)
                .map(gap -> gap.skillId())
                .collect(java.util.stream.Collectors.toSet());

        var expectedSkillsB = gapsB.stream()
                .filter(gap ->
                        gap.gapScore().signum() > 0)
                .map(gap -> gap.skillId())
                .collect(java.util.stream.Collectors.toSet());

        var actualSkillsA = stepsA.stream()
                .filter(step -> step.getSkill() != null)
                .map(step -> step.getSkill().getId())
                .collect(java.util.stream.Collectors.toSet());

        var actualSkillsB = stepsB.stream()
                .filter(step -> step.getSkill() != null)
                .map(step -> step.getSkill().getId())
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(expectedSkillsA, actualSkillsA);

        assertEquals(expectedSkillsB, actualSkillsB);

        assertEquals(
                expectedSkillsA.size() + 1,
                stepsA.size()
        );

        assertEquals(
                expectedSkillsB.size() + 1,
                stepsB.size()
        );

        assertEquals(1, stepsA.size());

        assertTrue(stepsB.size() > stepsA.size());

        assertNull(
                stepsA.get(stepsA.size() - 1).getSkill()
        );

        assertNull(
                stepsB.get(stepsB.size() - 1).getSkill()
        );
    }

    // ==================================================
    // TEST 3 - Current roadmap isolation
    // ==================================================

    @Test
    void studentsReceiveOnlyOwnCurrentRoadmap() {

        generateRoadmaps();

        Roadmap roadmapA = findRoadmap(assessmentA);

        Roadmap roadmapB = findRoadmap(assessmentB);

        var currentA = roadmapService.getCurrentRoadmap(
                studentA.getId()
        );

        var currentB = roadmapService.getCurrentRoadmap(
                studentB.getId()
        );

        assertEquals(
                roadmapA.getId(),
                responseRoadmapId(currentA)
        );

        assertEquals(
                roadmapB.getId(),
                responseRoadmapId(currentB)
        );

        assertNotEquals(
                responseRoadmapId(currentA),
                responseRoadmapId(currentB)
        );
    }

    // ==================================================
    // TEST 4 - Student A cannot read Student B roadmap
    // ==================================================

    @Test
    void studentACannotReadStudentBRoadmap() {

        generateRoadmaps();

        Long roadmapB = findRoadmap(
                assessmentB
        ).getId();

        assertNotNull(
                roadmapService.getRoadmapById(
                        studentB.getId(),
                        roadmapB
                )
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> roadmapService.getRoadmapById(
                                studentA.getId(),
                                roadmapB
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 5 - Student B cannot read Student A roadmap
    // ==================================================

    @Test
    void studentBCannotReadStudentARoadmap() {

        generateRoadmaps();

        Long roadmapA = findRoadmap(
                assessmentA
        ).getId();

        assertNotNull(
                roadmapService.getRoadmapById(
                        studentA.getId(),
                        roadmapA
                )
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> roadmapService.getRoadmapById(
                                studentB.getId(),
                                roadmapA
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 6 - Learning step ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsSteps() {

        generateRoadmaps();

        Long roadmapB = findRoadmap(
                assessmentB
        ).getId();

        var ownSteps = roadmapService.getRoadmapSteps(
                studentB.getId(),
                roadmapB
        );

        assertFalse(ownSteps.isEmpty());

        assertEquals(
                findSteps(roadmapB).size(),
                ownSteps.size()
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> roadmapService.getRoadmapSteps(
                                studentA.getId(),
                                roadmapB
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 7 - Learning resource ownership
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsStepResources() {

        generateRoadmaps();

        Long roadmapB = findRoadmap(
                assessmentB
        ).getId();

        RoadmapStep step = findSteps(roadmapB)
                .stream()
                .filter(item -> item.getSkill() != null)
                .findFirst()
                .orElseThrow();

        var ownResources = roadmapService.getStepResources(
                studentB.getId(),
                step.getId()
        );

        assertNotNull(ownResources);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> roadmapService.getStepResources(
                                studentA.getId(),
                                step.getId()
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 8 - Duplicate generation prevention
    // ==================================================

    @Test
    void repeatedGenerationDoesNotDuplicateRoadmaps() {

        generateRoadmaps();

        Long originalId = findRoadmap(
                assessmentB
        ).getId();

        int originalStepCount =
                findSteps(originalId).size();

        var response = roadmapService.generateRoadmap(
                studentB.getId()
        );

        entityManager.flush();

        entityManager.clear();

        assertEquals(
                originalId,
                responseRoadmapId(response)
        );

        assertEquals(
                originalId,
                findRoadmap(assessmentB).getId()
        );

        assertEquals(
                originalStepCount,
                findSteps(originalId).size()
        );

        assertEquals(
                1,
                roadmapService.getRoadmapHistory(
                        studentB.getId()
                ).size()
        );
    }

    // ==================================================
    // TEST 9 - Roadmap history isolation
    // ==================================================

    @Test
    void roadmapHistoryContainsOnlyOwnedRoadmaps() {

        generateRoadmaps();

        Long roadmapA = findRoadmap(
                assessmentA
        ).getId();

        Long roadmapB = findRoadmap(
                assessmentB
        ).getId();

        var historyA = roadmapService.getRoadmapHistory(
                studentA.getId()
        );

        var historyB = roadmapService.getRoadmapHistory(
                studentB.getId()
        );

        assertEquals(1, historyA.size());

        assertEquals(1, historyB.size());

        assertEquals(
                roadmapA,
                responseRoadmapId(historyA.get(0))
        );

        assertEquals(
                roadmapB,
                responseRoadmapId(historyB.get(0))
        );

        assertNotEquals(
                roadmapB,
                responseRoadmapId(historyA.get(0))
        );

        assertNotEquals(
                roadmapA,
                responseRoadmapId(historyB.get(0))
        );
    }

    // ==================================================
    // TEST 10 - Completed progress reporting isolation
    // ==================================================

    @Test
    void completedStepCountsRemainIsolated() {

        generateRoadmaps();

        Long roadmapA = findRoadmap(
                assessmentA
        ).getId();

        Long roadmapB = findRoadmap(
                assessmentB
        ).getId();

        assertEquals(0L, completedSteps(roadmapA));

        assertEquals(0L, completedSteps(roadmapB));

        RoadmapStep selectedStep = findSteps(roadmapB)
                .stream()
                .filter(step -> step.getSkill() != null)
                .findFirst()
                .orElseThrow();

        // Prepare completed-step fixture for Student B

        int updated = jdbc.update(
                """
                UPDATE roadmap_steps
                SET status = 'COMPLETED',
                    started_at = statement_timestamp(),
                    completed_at = statement_timestamp(),
                    updated_at = statement_timestamp()
                WHERE id = ?
                  AND roadmap_id = ?
                """,
                selectedStep.getId(),
                roadmapB
        );

        assertEquals(1, updated);

        entityManager.flush();

        entityManager.clear();

        assertEquals(0L, completedSteps(roadmapA));

        assertEquals(1L, completedSteps(roadmapB));

        var historyA = roadmapService.getRoadmapHistory(
                studentA.getId()
        );

        var historyB = roadmapService.getRoadmapHistory(
                studentB.getId()
        );

        assertEquals(1, historyA.size());

        assertEquals(1, historyB.size());

        Number countA = (Number) readProperty(
                historyA.get(0),
                "completedSteps",
                "completedStepCount",
                "getCompletedSteps"
        );

        Number countB = (Number) readProperty(
                historyB.get(0),
                "completedSteps",
                "completedStepCount",
                "getCompletedSteps"
        );

        assertEquals(0L, countA.longValue());

        assertEquals(1L, countB.longValue());
    }
}