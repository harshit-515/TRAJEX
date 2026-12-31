package com.trajex.backend.assessment;

import java.util.List;
import java.util.UUID;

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
class AssessmentResultIsolationIntegrationTest {

    // ==================================================
    // 1. Test dependencies
    // ==================================================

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

    private SubmitAssessmentRequest correctRequest;

    private SubmitAssessmentRequest incorrectRequest;

    // ==================================================
    // 3. Prepare test environment
    // ==================================================

    @BeforeEach
    void setUp() {

        Long roleId = jdbc.queryForObject(
                """
                SELECT id
                FROM job_roles
                WHERE code = 'frontend'
                """,
                Long.class
        );

        assertNotNull(roleId);

        JobRole targetRole = entityManager.find(
                JobRole.class,
                roleId
        );

        assertNotNull(targetRole);

        String passwordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );

        studentA = new User(
                "Result Student A",
                "result-test-a-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        studentB = new User(
                "Result Student B",
                "result-test-b-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        studentA.setTargetJobRole(targetRole);

        studentB.setTargetJobRole(targetRole);

        studentA = userRepository.saveAndFlush(studentA);

        studentB = userRepository.saveAndFlush(studentB);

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

        assertNotEquals(assessmentA, assessmentB);

        // Prepare different answer sets

        correctRequest = createSubmission(
                assessmentA,
                true
        );

        incorrectRequest = createSubmission(
                assessmentB,
                false
        );

        // Student A submits all correct answers

        assessmentService.submitAssessment(
                studentA.getId(),
                assessmentA,
                correctRequest
        );

        // Student B submits all incorrect answers

        assessmentService.submitAssessment(
                studentB.getId(),
                assessmentB,
                incorrectRequest
        );

        entityManager.flush();

        entityManager.clear();
    }

    // ==================================================
    // 4. Generate test answer sets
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
                answers.size(),
                "Exactly 30 answers are required"
        );

        return new SubmitAssessmentRequest(answers);
    }

    // ==================================================
    // 5. Read assessment results
    // ==================================================

    private AssessmentResultResponse getResults(
            User student,
            Long assessmentId) {

        return assessmentService.getAssessmentResults(
                student.getId(),
                assessmentId
        );
    }

    // ==================================================
    // 6. Convert percentage to double
    // ==================================================

    private double percentage(Object value) {

        assertNotNull(value);

        return Double.parseDouble(
                value.toString()
        );
    }

    // ==================================================
    // TEST 1 - Student A receives 100 percent
    // ==================================================

    @Test
    void studentAReceivesPerfectScore() {

        var result = getResults(
                studentA,
                assessmentA
        );

        assertNotNull(result);

        assertEquals(
                assessmentA,
                result.assessmentId()
        );

        assertEquals(
                30,
                result.totalQuestions()
        );

        assertEquals(
                30,
                result.correctAnswers()
        );

        assertEquals(
                0,
                result.incorrectAnswers()
        );

        assertEquals(
                100.0,
                percentage(result.scorePercentage()),
                0.001
        );
    }

    // ==================================================
    // TEST 2 - Student B receives zero percent
    // ==================================================

    @Test
    void studentBReceivesZeroScore() {

        var result = getResults(
                studentB,
                assessmentB
        );

        assertNotNull(result);

        assertEquals(
                assessmentB,
                result.assessmentId()
        );

        assertEquals(
                30,
                result.totalQuestions()
        );

        assertEquals(
                0,
                result.correctAnswers()
        );

        assertEquals(
                30,
                result.incorrectAnswers()
        );

        assertEquals(
                0.0,
                percentage(result.scorePercentage()),
                0.001
        );
    }

    // ==================================================
    // TEST 3 - Student A cannot read Student B results
    // ==================================================

    @Test
    void studentACannotReadStudentBResults() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.getAssessmentResults(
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
    // TEST 4 - Student B cannot read Student A results
    // ==================================================

    @Test
    void studentBCannotReadStudentAResults() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.getAssessmentResults(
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
    // TEST 5 - Student A skill result isolation
    // ==================================================

    @Test
    void studentAReceivesOnlyPerfectSkillResults() {

        var result = getResults(
                studentA,
                assessmentA
        );

        var skills = result.skillResults();

        assertNotNull(skills);

        assertEquals(
                10,
                skills.size()
        );

        assertEquals(
                10L,
                skills.stream()
                        .map(SkillResultResponse::skillId)
                        .distinct()
                        .count()
        );

        for (var skill : skills) {

            assertEquals(
                    3,
                    skill.totalQuestions()
            );

            assertEquals(
                    3,
                    skill.correctAnswers()
            );

            assertEquals(
                    0,
                    skill.incorrectAnswers()
            );

            assertEquals(
                    100.0,
                    percentage(skill.scorePercentage()),
                    0.001
            );
        }
    }

    // ==================================================
    // TEST 6 - Student B skill result isolation
    // ==================================================

    @Test
    void studentBReceivesOnlyZeroSkillResults() {

        var result = getResults(
                studentB,
                assessmentB
        );

        var skills = result.skillResults();

        assertNotNull(skills);

        assertEquals(
                10,
                skills.size()
        );

        assertEquals(
                10L,
                skills.stream()
                        .map(SkillResultResponse::skillId)
                        .distinct()
                        .count()
        );

        for (var skill : skills) {

            assertEquals(
                    3,
                    skill.totalQuestions()
            );

            assertEquals(
                    0,
                    skill.correctAnswers()
            );

            assertEquals(
                    3,
                    skill.incorrectAnswers()
            );

            assertEquals(
                    0.0,
                    percentage(skill.scorePercentage()),
                    0.001
            );
        }
    }

    // ==================================================
    // TEST 7 - Student A history score isolation
    // ==================================================

    @Test
    void studentAHistoryContainsOnlyOwnScore() {

        var history = assessmentService
                .getAssessmentHistory(
                        studentA.getId()
                );

        assertNotNull(history);

        assertEquals(1, history.size());

        var record = history.get(0);

        assertEquals(
                assessmentA,
                record.assessmentId()
        );

        assertNotEquals(
                assessmentB,
                record.assessmentId()
        );

        assertEquals(
                30,
                record.correctAnswers()
        );

        assertEquals(
                100.0,
                percentage(record.scorePercentage()),
                0.001
        );
    }

    // ==================================================
    // TEST 8 - Student B history score isolation
    // ==================================================

    @Test
    void studentBHistoryContainsOnlyOwnScore() {

        var history = assessmentService
                .getAssessmentHistory(
                        studentB.getId()
                );

        assertNotNull(history);

        assertEquals(1, history.size());

        var record = history.get(0);

        assertEquals(
                assessmentB,
                record.assessmentId()
        );

        assertNotEquals(
                assessmentA,
                record.assessmentId()
        );

        assertEquals(
                0,
                record.correctAnswers()
        );

        assertEquals(
                0.0,
                percentage(record.scorePercentage()),
                0.001
        );
    }

    // ==================================================
    // TEST 9 - Reject duplicate submissions
    // ==================================================

    @Test
    void completedAssessmentCannotBeSubmittedAgain() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.submitAssessment(
                                studentA.getId(),
                                assessmentA,
                                correctRequest
                        )
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );
    }

    // ==================================================
    // TEST 10 - Preserve scores after rejected submission
    // ==================================================

    @Test
    void rejectedSubmissionDoesNotChangeExistingScores() {

        var replacementRequest = createSubmission(
                assessmentA,
                false
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.submitAssessment(
                                studentB.getId(),
                                assessmentA,
                                replacementRequest
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        entityManager.flush();

        entityManager.clear();

        var resultA = getResults(
                studentA,
                assessmentA
        );

        var resultB = getResults(
                studentB,
                assessmentB
        );

        assertEquals(
                100.0,
                percentage(resultA.scorePercentage()),
                0.001
        );

        assertEquals(
                0.0,
                percentage(resultB.scorePercentage()),
                0.001
        );

        assertEquals(
                30,
                resultA.correctAnswers()
        );

        assertEquals(
                0,
                resultB.correctAnswers()
        );

        assertEquals(
                10,
                resultA.skillResults().size()
        );

        assertEquals(
                10,
                resultB.skillResults().size()
        );
    }
}