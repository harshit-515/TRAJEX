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
class AssessmentOwnershipIntegrationTest {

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
    // 2. Temporary test accounts
    // ==================================================

    private User studentA;

    private User studentB;

    private Long assessmentA;

    private Long assessmentB;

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

        assertNotNull(
                roleId,
                "Frontend job role is required"
        );

        JobRole targetRole = entityManager.find(
                JobRole.class,
                roleId
        );

        assertNotNull(targetRole);

        String passwordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );

        studentA = new User(
                "Assessment Student A",
                "ownership-test-a-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        studentB = new User(
                "Assessment Student B",
                "ownership-test-b-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        studentA.setTargetJobRole(targetRole);

        studentB.setTargetJobRole(targetRole);

        studentA = userRepository.saveAndFlush(studentA);

        studentB = userRepository.saveAndFlush(studentB);

        assessmentService.startAssessment(
                studentA.getId()
        );

        assessmentService.startAssessment(
                studentB.getId()
        );

        entityManager.flush();

        assessmentA = findAssessmentId(
                studentA.getId()
        );

        assessmentB = findAssessmentId(
                studentB.getId()
        );

        assertNotNull(assessmentA);

        assertNotNull(assessmentB);

        entityManager.clear();
    }

    // ==================================================
    // 4. Find assessment ID
    // ==================================================

    private Long findAssessmentId(Long userId) {

        return jdbc.queryForObject(
                """
                SELECT id
                FROM assessments
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );
    }

    // ==================================================
    // 5. Retrieve assessment owner
    // ==================================================

    private Long findOwner(Long assessmentId) {

        return jdbc.queryForObject(
                """
                SELECT user_id
                FROM assessments
                WHERE id = ?
                """,
                Long.class,
                assessmentId
        );
    }

    // ==================================================
    // 6. Retrieve assessment status
    // ==================================================

    private String findStatus(Long assessmentId) {

        entityManager.flush();

        return jdbc.queryForObject(
                """
                SELECT status
                FROM assessments
                WHERE id = ?
                """,
                String.class,
                assessmentId
        );
    }

    // ==================================================
    // TEST 1 - Separate student assessments
    // ==================================================

    @Test
    void studentsReceiveSeparateAssessments() {

        assertNotEquals(
                studentA.getId(),
                studentB.getId()
        );

        assertNotEquals(
                assessmentA,
                assessmentB
        );

        assertEquals(
                studentA.getId(),
                findOwner(assessmentA)
        );

        assertEquals(
                studentB.getId(),
                findOwner(assessmentB)
        );
    }

    // ==================================================
    // TEST 2 - Resume own assessment
    // ==================================================

    @Test
    void studentResumesOwnAssessment() {

        var response = assessmentService.startAssessment(
                studentA.getId()
        );

        entityManager.flush();

        assertNotNull(response);

        assertEquals(
                assessmentA,
                response.assessmentId()
        );

        assertNotEquals(
                assessmentB,
                response.assessmentId()
        );

        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM assessments
                WHERE user_id = ?
                """,
                Integer.class,
                studentA.getId()
        );

        assertEquals(1, count.intValue());
    }

    // ==================================================
    // TEST 3 - Access own assessment details
    // ==================================================

    @Test
    void studentCanReadOwnAssessment() {

        var response = assessmentService.getAssessmentById(
                studentA.getId(),
                assessmentA
        );

        assertNotNull(response);

        assertEquals(
                assessmentA,
                response.assessmentId()
        );

        assertEquals(
                studentA.getId(),
                findOwner(assessmentA)
        );
    }

    // ==================================================
    // TEST 4 - Reject another student's assessment
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsAssessment() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.getAssessmentById(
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
    // TEST 5 - Retrieve own assessment questions
    // ==================================================

    @Test
    void studentCanReadOwnQuestions() {

        List<AssessmentQuestionResponse> questions =
                assessmentService.getAssessmentQuestions(
                        studentA.getId(),
                        assessmentA
                );

        assertNotNull(questions);

        assertEquals(
                30,
                questions.size()
        );

        assertEquals(
                studentA.getId(),
                findOwner(assessmentA)
        );
    }

    // ==================================================
    // TEST 6 - Reject another student's questions
    // ==================================================

    @Test
    void studentCannotReadAnotherStudentsQuestions() {

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService
                                .getAssessmentQuestions(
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
    // TEST 7 - Student A history isolation
    // ==================================================

    @Test
    void studentAHistoryContainsOnlyOwnAssessment() {

        List<AssessmentHistoryResponse> history =
                assessmentService.getAssessmentHistory(
                        studentA.getId()
                );

        assertNotNull(history);

        assertEquals(1, history.size());

        assertEquals(
                assessmentA,
                history.get(0).assessmentId()
        );

        assertNotEquals(
                assessmentB,
                history.get(0).assessmentId()
        );
    }

    // ==================================================
    // TEST 8 - Student B history isolation
    // ==================================================

    @Test
    void studentBHistoryContainsOnlyOwnAssessment() {

        List<AssessmentHistoryResponse> history =
                assessmentService.getAssessmentHistory(
                        studentB.getId()
                );

        assertNotNull(history);

        assertEquals(1, history.size());

        assertEquals(
                assessmentB,
                history.get(0).assessmentId()
        );

        assertNotEquals(
                assessmentA,
                history.get(0).assessmentId()
        );
    }

    // ==================================================
    // TEST 9 - Reject unauthorized abandonment
    // ==================================================

    @Test
    void studentCannotAbandonAnotherStudentsAssessment() {

        assertEquals(
                "IN_PROGRESS",
                findStatus(assessmentA)
        );

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.abandonAssessment(
                                studentB.getId(),
                                assessmentA
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "IN_PROGRESS",
                findStatus(assessmentA)
        );

        assertEquals(
                studentA.getId(),
                findOwner(assessmentA)
        );
    }

    // ==================================================
    // TEST 10 - Reject unauthorized submission
    // ==================================================

    @Test
    void studentCannotSubmitAnotherStudentsAssessment() {

        assertEquals(
                "IN_PROGRESS",
                findStatus(assessmentA)
        );

        List<AssessmentAnswerRequest> answers =
                jdbc.query(
                        """
                        SELECT aq.id AS assignment_id,
                               MIN(qo.id) AS option_id
                        FROM assessment_questions aq
                        JOIN question_options qo
                            ON qo.question_id = aq.question_id
                        WHERE aq.assessment_id = ?
                        GROUP BY aq.id
                        ORDER BY aq.id
                        """,
                        (rs, row) -> new AssessmentAnswerRequest(
                                rs.getLong("assignment_id"),
                                rs.getLong("option_id")
                        ),
                        assessmentA
                );

        assertEquals(30, answers.size());

        SubmitAssessmentRequest request =
                new SubmitAssessmentRequest(answers);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> assessmentService.submitAssessment(
                                studentB.getId(),
                                assessmentA,
                                request
                        )
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "IN_PROGRESS",
                findStatus(assessmentA)
        );

        assertEquals(
                studentA.getId(),
                findOwner(assessmentA)
        );
    }
}