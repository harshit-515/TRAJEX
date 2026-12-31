package com.trajex.backend.skillgap;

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
class SkillGapIsolationIntegrationTest {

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
                "Skill Gap Student " + identifier,
                "skillgap-test-" + UUID.randomUUID()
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
    // TEST 1 - Student A latest analysis isolation
    // ==================================================

    @Test
    void studentAReceivesOwnLatestAnalysis() {

        var analysis = latestAnalysis(studentA);

        assertNotNull(analysis);

        assertEquals(
                assessmentA,
                analysis.assessmentId()
        );

        assertNotEquals(
                assessmentB,
                analysis.assessmentId()
        );

        assertNotNull(analysis.skillGaps());

        assertEquals(
                10,
                analysis.skillGaps().size()
        );
    }

    // ==================================================
    // TEST 2 - Student B latest analysis isolation
    // ==================================================

    @Test
    void studentBReceivesOwnLatestAnalysis() {

        var analysis = latestAnalysis(studentB);

        assertNotNull(analysis);

        assertEquals(
                assessmentB,
                analysis.assessmentId()
        );

        assertNotEquals(
                assessmentA,
                analysis.assessmentId()
        );

        assertNotNull(analysis.skillGaps());

        assertEquals(
                10,
                analysis.skillGaps().size()
        );
    }

    // ==================================================
    // TEST 3 - Student A cannot access Student B analysis
    // ==================================================

    @Test
    void studentACannotReadStudentBAnalysis() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> skillGapService.getSkillGapAnalysis(
                                studentA.getId(),
                                assessmentB
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 4 - Student B cannot access Student A analysis
    // ==================================================

    @Test
    void studentBCannotReadStudentAAnalysis() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> skillGapService.getSkillGapAnalysis(
                                studentB.getId(),
                                assessmentA
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 5 - Perfect job readiness calculation
    // ==================================================

    @Test
    void studentAReceivesPerfectJobReadiness() {

        var analysis = latestAnalysis(studentA);

        assertEquals(
                assessmentA,
                analysis.assessmentId()
        );

        assertEquals(
                100.0,
                numericValue(
                        analysis.jobReadinessPercentage()
                ),
                0.001
        );

        assertEquals(
                "JOB_READY",
                analysis.readinessLevel()
        );
    }

    // ==================================================
    // TEST 6 - Zero job readiness calculation
    // ==================================================

    @Test
    void studentBReceivesZeroJobReadiness() {

        var analysis = latestAnalysis(studentB);

        assertEquals(
                assessmentB,
                analysis.assessmentId()
        );

        assertEquals(
                0.0,
                numericValue(
                        analysis.jobReadinessPercentage()
                ),
                0.001
        );

        assertEquals(
                "BEGINNER",
                analysis.readinessLevel()
        );
    }

    // ==================================================
    // TEST 7 - Perfect individual skill results
    // ==================================================

    @Test
    void studentAHasZeroSkillGaps() {

        var analysis = latestAnalysis(studentA);

        var skills = analysis.skillGaps();

        assertNotNull(skills);

        assertEquals(
                10,
                skills.size()
        );

        assertEquals(
                10L,
                skills.stream()
                        .map(SkillGapResponse::skillId)
                        .distinct()
                        .count()
        );

        for (var skill : skills) {

            assertNotNull(skill.skillId());

            assertNotNull(skill.skillName());

            assertEquals(
                    100.0,
                    numericValue(skill.achievedScore()),
                    0.001
            );

            assertEquals(
                    0.0,
                    numericValue(skill.gapScore()),
                    0.001
            );

            assertEquals(
                    "STRONG",
                    skill.status()
            );

            assertEquals(
                    "LOW",
                    skill.priority()
            );
        }
    }

    // ==================================================
    // TEST 8 - Individual skill gap calculation
    // ==================================================

    @Test
    void studentBHasCorrectSkillGaps() {

        var analysis = latestAnalysis(studentB);

        var skills = analysis.skillGaps();

        assertNotNull(skills);

        assertEquals(
                10,
                skills.size()
        );

        assertEquals(
                10L,
                skills.stream()
                        .map(SkillGapResponse::skillId)
                        .distinct()
                        .count()
        );

        BigDecimal previousGap = null;

        for (var skill : skills) {

            assertNotNull(skill.skillId());

            assertNotNull(skill.skillName());

            double required =
                    numericValue(skill.requiredScore());

            double achieved =
                    numericValue(skill.achievedScore());

            double expectedGap =
                    Math.max(required - achieved, 0.0);

            assertEquals(
                    0.0,
                    achieved,
                    0.001
            );

            assertEquals(
                    expectedGap,
                    numericValue(skill.gapScore()),
                    0.001
            );

            // Verify skill classification

            String expectedStatus =
                    expectedGap == 0
                            ? "STRONG"
                            : expectedGap <= 20
                                    ? "IMPROVEMENT_NEEDED"
                                    : "WEAK";

            String expectedPriority =
                    expectedGap == 0
                            ? "LOW"
                            : expectedGap <= 20
                                    ? "MEDIUM"
                                    : "HIGH";

            assertEquals(
                    expectedStatus,
                    skill.status()
            );

            assertEquals(
                    expectedPriority,
                    skill.priority()
            );

            // Verify descending gap order

            if (previousGap != null) {

                assertTrue(
                        previousGap.compareTo(
                                skill.gapScore()
                        ) >= 0,
                        "Skill gaps must be sorted in descending order"
                );
            }

            previousGap = skill.gapScore();
        }
    }

    // ==================================================
    // TEST 9 - Reject incomplete assessment analysis
    // ==================================================

    @Test
    void incompleteAssessmentCannotGenerateAnalysis() {

        User studentC = createStudent("C");

        Long incompleteAssessment =
                assessmentService.startAssessment(
                        studentC.getId()
                ).assessmentId();

        entityManager.flush();

        entityManager.clear();

        assertNotNull(incompleteAssessment);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> skillGapService.getSkillGapAnalysis(
                                studentC.getId(),
                                incompleteAssessment
                        )
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 10 - No completed assessment isolation
    // ==================================================

    @Test
    void studentWithoutCompletedAssessmentGetsNoAnalysis() {

        User studentD = createStudent("D");

        entityManager.flush();

        entityManager.clear();

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> skillGapService
                                .getLatestSkillGapAnalysis(
                                        studentD.getId()
                                )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );
    }
}