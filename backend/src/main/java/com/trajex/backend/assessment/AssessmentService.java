package com.trajex.backend.assessment;

import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.skill.Skill;
import com.trajex.backend.user.User;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AssessmentService {

    private static final int SKILLS_PER_ASSESSMENT = 10;
    private static final int QUESTIONS_PER_SKILL = 3;

    private static final int TOTAL_QUESTIONS =
            SKILLS_PER_ASSESSMENT * QUESTIONS_PER_SKILL;

    private final AssessmentRepository assessmentRepository;

    private final AssessmentQuestionRepository assessmentQuestionRepository;

    private final AssessmentAnswerRepository assessmentAnswerRepository;

    private final AssessmentResultRepository assessmentResultRepository;

    private final QuestionRepository questionRepository;

    private final QuestionOptionRepository questionOptionRepository;

    private final JdbcTemplate jdbcTemplate;

    private final EntityManager entityManager;

    public AssessmentService(
            AssessmentRepository assessmentRepository,
            AssessmentQuestionRepository assessmentQuestionRepository,
            AssessmentAnswerRepository assessmentAnswerRepository,
            AssessmentResultRepository assessmentResultRepository,
            QuestionRepository questionRepository,
            QuestionOptionRepository questionOptionRepository,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager) {

        this.assessmentRepository = assessmentRepository;
        this.assessmentQuestionRepository = assessmentQuestionRepository;
        this.assessmentAnswerRepository = assessmentAnswerRepository;
        this.assessmentResultRepository = assessmentResultRepository;
        this.questionRepository = questionRepository;
        this.questionOptionRepository = questionOptionRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
    }

    // ==========================================
    // 1. START ASSESSMENT
    // ==========================================

    @Transactional
    public StartAssessmentResponse startAssessment(Long userId) {

        Long jobRoleId = getLockedTargetRoleId(userId);

        if (jobRoleId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a target job role first"
            );
        }

        var existingAssessment = assessmentRepository
                .findFirstByUser_IdAndJobRole_IdAndStatusOrderByStartedAtDescIdDesc(
                        userId,
                        jobRoleId,
                        Assessment.AssessmentStatus.IN_PROGRESS
                );

        // Resume existing assessment
        if (existingAssessment.isPresent()) {
            return mapToStartResponse(
                    existingAssessment.get(),
                    "Existing assessment resumed successfully"
            );
        }

        User user = entityManager.getReference(
                User.class,
                userId
        );

        JobRole jobRole = entityManager.find(
                JobRole.class,
                jobRoleId
        );

        if (jobRole == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Target job role not found"
            );
        }

        // Fetch required skills for selected job role
        List<Long> skillIds = jdbcTemplate.queryForList("""
                SELECT skill_id
                FROM role_skills
                WHERE job_role_id = ?
                ORDER BY skill_id
                """,
                Long.class,
                jobRoleId
        );

        if (skillIds.size() != SKILLS_PER_ASSESSMENT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Job role must contain exactly 10 skills"
            );
        }

        List<Question> selectedQuestions = new ArrayList<>();

        // Select one easy, medium and hard question per skill
        for (Long skillId : skillIds) {

            selectedQuestions.add(
                    getRandomQuestion(
                            skillId,
                            Question.Difficulty.EASY
                    )
            );

            selectedQuestions.add(
                    getRandomQuestion(
                            skillId,
                            Question.Difficulty.MEDIUM
                    )
            );

            selectedQuestions.add(
                    getRandomQuestion(
                            skillId,
                            Question.Difficulty.HARD
                    )
            );
        }

        if (selectedQuestions.size() != TOTAL_QUESTIONS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to generate complete assessment"
            );
        }

        validateQuestionOptions(selectedQuestions);

        // Randomize question order
        Collections.shuffle(selectedQuestions);

        Assessment assessment = new Assessment(
                user,
                jobRole,
                selectedQuestions.size()
        );

        assessment = assessmentRepository.save(assessment);

        List<AssessmentQuestion> assignments = new ArrayList<>();

        int questionOrder = 1;

        for (Question question : selectedQuestions) {

            AssessmentQuestion assignment =
                    new AssessmentQuestion(
                            assessment,
                            question,
                            questionOrder++
                    );

            assignments.add(assignment);
        }

        assessmentQuestionRepository.saveAll(assignments);

        return mapToStartResponse(
                assessment,
                "Assessment started successfully"
        );
    }

    // ==========================================
    // 2. GET ASSESSMENT DETAILS
    // ==========================================

    public StartAssessmentResponse getAssessmentById(
            Long userId,
            Long assessmentId) {

        Assessment assessment = getOwnedAssessment(
                userId,
                assessmentId
        );

        return mapToStartResponse(
                assessment,
                "Assessment retrieved successfully"
        );
    }

    // ==========================================
    // 3. GET ASSESSMENT QUESTIONS
    // ==========================================

    public List<AssessmentQuestionResponse> getAssessmentQuestions(
            Long userId,
            Long assessmentId) {

        Assessment assessment = getOwnedAssessment(
                userId,
                assessmentId
        );

        if (!assessment.isInProgress()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Assessment is not in progress"
            );
        }

        List<AssessmentQuestion> assignments =
                assessmentQuestionRepository
                        .findByAssessment_IdOrderByQuestionOrderAsc(
                                assessmentId
                        );

        validateAssignments(assessment, assignments);

        List<Long> questionIds = assignments.stream()
                .map(item -> item.getQuestion().getId())
                .toList();

        Map<Long, List<QuestionOption>> optionsByQuestion =
                questionOptionRepository
                        .findAllByQuestionIds(questionIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                option -> option.getQuestion().getId()
                        ));

        List<AssessmentQuestionResponse> responses =
                new ArrayList<>();

        for (AssessmentQuestion assignment : assignments) {

            Question question = assignment.getQuestion();

            Skill skill = question.getSkill();

            List<QuestionOption> questionOptions =
                    optionsByQuestion.getOrDefault(
                            question.getId(),
                            List.of()
                    );

            if (questionOptions.size() != 4) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid question option configuration"
                );
            }

            List<AssessmentOptionResponse> options =
                    questionOptions.stream()
                            .map(option ->
                                    new AssessmentOptionResponse(
                                            option.getId(),
                                            option.getOptionText(),
                                            option.getOptionOrder()
                                    )
                            )
                            .toList();

            AssessmentQuestionResponse response =
                    new AssessmentQuestionResponse(
                            assignment.getId(),
                            question.getId(),
                            assignment.getQuestionOrder(),
                            skill.getId(),
                            skill.getName(),
                            question.getQuestionText(),
                            question.getDifficulty(),
                            options
                    );

            responses.add(response);
        }

        return responses;
    }

    // ==========================================
    // 4. SUBMIT ASSESSMENT
    // ==========================================

    @Transactional
    public AssessmentResultResponse submitAssessment(
            Long userId,
            Long assessmentId,
            SubmitAssessmentRequest request) {

        // Prevent concurrent submissions
        lockAssessment(userId, assessmentId);

        Assessment assessment = getOwnedAssessment(
                userId,
                assessmentId
        );

        if (!assessment.isInProgress()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Assessment has already been submitted or abandoned"
            );
        }

        if (request == null ||
                request.answers() == null ||
                request.answers().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one answer is required"
            );
        }

        if (request.answers().size() > assessment.getTotalQuestions()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Too many answers submitted"
            );
        }

        List<AssessmentQuestion> assignments =
                assessmentQuestionRepository
                        .findByAssessment_IdOrderByQuestionOrderAsc(
                                assessmentId
                        );

        validateAssignments(assessment, assignments);

        Map<Long, AssessmentQuestion> assignmentMap =
                assignments.stream()
                        .collect(Collectors.toMap(
                                assignment -> assignment.getId(),
                                assignment -> assignment
                        ));

        List<Long> questionIds = assignments.stream()
                .map(item -> item.getQuestion().getId())
                .toList();

        Map<Long, QuestionOption> optionMap =
                questionOptionRepository
                        .findAllByQuestionIds(questionIds)
                        .stream()
                        .collect(Collectors.toMap(
                                option -> option.getId(),
                                option -> option
                        ));

        Set<Long> answeredQuestionIds = new HashSet<>();

        List<AssessmentAnswer> submittedAnswers =
                new ArrayList<>();

        Map<Long, Skill> skillMap = new LinkedHashMap<>();

        Map<Long, Integer> totalBySkill = new HashMap<>();

        Map<Long, Integer> correctBySkill = new HashMap<>();

        // Count all assigned questions
        for (AssessmentQuestion assignment : assignments) {

            Skill skill = assignment.getQuestion().getSkill();

            skillMap.put(skill.getId(), skill);

                        totalBySkill.merge(
                    skill.getId(),
                    1,
                    (first, second) -> first + second
            );
        }

        int correctAnswers = 0;

        // Validate and evaluate submitted answers
        for (AssessmentAnswerRequest answerRequest
                : request.answers()) {

            if (answerRequest == null ||
                    answerRequest.assessmentQuestionId() == null ||
                    answerRequest.selectedOptionId() == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid answer details"
                );
            }

            Long assignmentId =
                    answerRequest.assessmentQuestionId();

            Long selectedOptionId =
                    answerRequest.selectedOptionId();

            // Prevent duplicate answers
            if (!answeredQuestionIds.add(assignmentId)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate answer for the same question"
                );
            }

            AssessmentQuestion assignment =
                    assignmentMap.get(assignmentId);

            if (assignment == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Question does not belong to this assessment"
                );
            }

            QuestionOption selectedOption =
                    optionMap.get(selectedOptionId);

            if (selectedOption == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid selected option"
                );
            }

            // Verify option belongs to the question
            if (!assignment.getQuestion().getId()
                    .equals(selectedOption.getQuestion().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected option does not belong to this question"
                );
            }

            AssessmentAnswer answer = new AssessmentAnswer(
                    assignment,
                    selectedOption
            );

            submittedAnswers.add(answer);

            if (answer.isCorrect()) {

                correctAnswers++;

                Long skillId = assignment
                        .getQuestion()
                        .getSkill()
                        .getId();

                                correctBySkill.merge(
                        skillId,
                        1,
                        (first, second) -> first + second
                );
            }
        }

        // Save submitted answers
        assessmentAnswerRepository.saveAll(submittedAnswers);

        // Complete assessment and calculate overall score
        assessment.completeAssessment(correctAnswers);

        assessmentRepository.save(assessment);

        // Generate individual skill results
        List<AssessmentResult> skillResults = new ArrayList<>();

        for (Map.Entry<Long, Skill> entry : skillMap.entrySet()) {

            Long skillId = entry.getKey();

            Skill skill = entry.getValue();

            int totalQuestions = totalBySkill.get(skillId);

            int skillCorrectAnswers =
                    correctBySkill.getOrDefault(skillId, 0);

            AssessmentResult result = new AssessmentResult(
                    assessment,
                    skill,
                    totalQuestions,
                    skillCorrectAnswers
            );

            skillResults.add(result);
        }

        assessmentResultRepository.saveAll(skillResults);

        return mapToResultResponse(
                assessment,
                skillResults,
                "Assessment completed successfully"
        );
    }

    // ==========================================
    // 5. GET ASSESSMENT RESULTS
    // ==========================================

    public AssessmentResultResponse getAssessmentResults(
            Long userId,
            Long assessmentId) {

        Assessment assessment = getOwnedAssessment(
                userId,
                assessmentId
        );

        if (!assessment.isCompleted()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Assessment has not been completed"
            );
        }

        List<AssessmentResult> results =
                assessmentResultRepository
                        .findResultsByAssessmentAndUser(
                                assessmentId,
                                userId
                        );

        if (results.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assessment results not found"
            );
        }

        return mapToResultResponse(
                assessment,
                results,
                "Assessment results retrieved successfully"
        );
    }

    // ==========================================
    // 6. GET ASSESSMENT HISTORY
    // ==========================================

    public List<AssessmentHistoryResponse> getAssessmentHistory(
            Long userId) {

        return assessmentRepository
                .findByUser_IdOrderByStartedAtDescIdDesc(userId)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    // ==========================================
    // 7. ABANDON ASSESSMENT
    // ==========================================

    @Transactional
    public StartAssessmentResponse abandonAssessment(
            Long userId,
            Long assessmentId) {

        lockAssessment(userId, assessmentId);

        Assessment assessment = getOwnedAssessment(
                userId,
                assessmentId
        );

        if (!assessment.isInProgress()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Assessment is not in progress"
            );
        }

        assessment.abandonAssessment();

        assessmentRepository.save(assessment);

        return mapToStartResponse(
                assessment,
                "Assessment abandoned successfully"
        );
    }

    // ==========================================
    // 8. GET RANDOM QUESTION
    // ==========================================

    private Question getRandomQuestion(
            Long skillId,
            Question.Difficulty difficulty) {

        List<Question> questions = questionRepository
                .findRandomQuestionsBySkillAndDifficulty(
                        skillId,
                        difficulty.name(),
                        1
                );

        if (questions.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient questions for skill ID "
                            + skillId
                            + " and difficulty "
                            + difficulty.name()
            );
        }

        return questions.get(0);
    }

    // ==========================================
    // 9. VALIDATE QUESTION OPTIONS
    // ==========================================

    private void validateQuestionOptions(
            List<Question> questions) {

        List<Long> questionIds = questions.stream()
                .map(question -> question.getId())
                .toList();

        Map<Long, List<QuestionOption>> optionsByQuestion =
                questionOptionRepository
                        .findAllByQuestionIds(questionIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                option -> option.getQuestion().getId()
                        ));

        for (Question question : questions) {

            List<QuestionOption> options =
                    optionsByQuestion.getOrDefault(
                            question.getId(),
                            List.of()
                    );

            long correctCount = options.stream()
                    .filter(option -> option.isCorrect())
                    .count();

            if (options.size() != 4 || correctCount != 1) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid question configuration for ID "
                                + question.getId()
                );
            }
        }
    }

    // ==========================================
    // 10. VERIFY ASSESSMENT OWNERSHIP
    // ==========================================

    private Assessment getOwnedAssessment(
            Long userId,
            Long assessmentId) {

        return assessmentRepository
                .findByIdAndUser_Id(
                        assessmentId,
                        userId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Assessment not found"
                        )
                );
    }

    // ==========================================
    // 11. GET USER TARGET JOB ROLE
    // ==========================================

    private Long getLockedTargetRoleId(Long userId) {

        List<Long> targetRoles = jdbcTemplate.query("""
                SELECT target_job_role_id
                FROM users
                WHERE id = ?
                  AND is_active = TRUE
                FOR UPDATE
                """,
                (rs, rowNum) ->
                        rs.getObject(
                                "target_job_role_id",
                                Long.class
                        ),
                userId
        );

        if (targetRoles.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Active user not found"
            );
        }

        return targetRoles.get(0);
    }

    // ==========================================
    // 12. LOCK ASSESSMENT
    // ==========================================

    private void lockAssessment(
            Long userId,
            Long assessmentId) {

        List<Long> ids = jdbcTemplate.queryForList("""
                SELECT id
                FROM assessments
                WHERE id = ?
                  AND user_id = ?
                FOR UPDATE
                """,
                Long.class,
                assessmentId,
                userId
        );

        if (ids.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assessment not found"
            );
        }
    }

    // ==========================================
    // 13. VALIDATE ASSIGNED QUESTIONS
    // ==========================================

    private void validateAssignments(
            Assessment assessment,
            List<AssessmentQuestion> assignments) {

        if (assignments.size() != assessment.getTotalQuestions()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Incomplete assessment question assignments"
            );
        }
    }

    // ==========================================
    // 14. MAP START RESPONSE
    // ==========================================

    private StartAssessmentResponse mapToStartResponse(
            Assessment assessment,
            String message) {

        JobRole jobRole = assessment.getJobRole();

        return new StartAssessmentResponse(
                assessment.getId(),
                jobRole.getId(),
                jobRole.getCode(),
                jobRole.getName(),
                assessment.getStatus(),
                assessment.getTotalQuestions(),
                assessment.getStartedAt(),
                message
        );
    }

    // ==========================================
    // 15. MAP SKILL RESULT RESPONSE
    // ==========================================

    private SkillResultResponse mapToSkillResult(
            AssessmentResult result) {

        Skill skill = result.getSkill();

        int incorrectAnswers =
                result.getTotalQuestions()
                        - result.getCorrectAnswers();

        return new SkillResultResponse(
                skill.getId(),
                skill.getCode(),
                skill.getName(),
                result.getTotalQuestions(),
                result.getCorrectAnswers(),
                incorrectAnswers,
                result.getScorePercentage()
        );
    }

    // ==========================================
    // 16. MAP ASSESSMENT RESULT RESPONSE
    // ==========================================

    private AssessmentResultResponse mapToResultResponse(
            Assessment assessment,
            List<AssessmentResult> results,
            String message) {

        JobRole jobRole = assessment.getJobRole();

        int incorrectAnswers =
                assessment.getTotalQuestions()
                        - assessment.getCorrectAnswers();

        List<SkillResultResponse> skillResults =
                results.stream()
                        .map(this::mapToSkillResult)
                        .sorted(Comparator.comparing(
                                result -> result.skillName()
                        ))
                        .toList();

        return new AssessmentResultResponse(
                assessment.getId(),
                jobRole.getId(),
                jobRole.getCode(),
                jobRole.getName(),
                assessment.getStatus(),
                assessment.getTotalQuestions(),
                assessment.getCorrectAnswers(),
                incorrectAnswers,
                assessment.getScorePercentage(),
                assessment.getStartedAt(),
                assessment.getSubmittedAt(),
                skillResults,
                message
        );
    }

    // ==========================================
    // 17. MAP ASSESSMENT HISTORY RESPONSE
    // ==========================================

    private AssessmentHistoryResponse mapToHistoryResponse(
            Assessment assessment) {

        JobRole jobRole = assessment.getJobRole();

        Integer incorrectAnswers = null;

        if (assessment.getCorrectAnswers() != null) {

            incorrectAnswers =
                    assessment.getTotalQuestions()
                            - assessment.getCorrectAnswers();
        }

        return new AssessmentHistoryResponse(
                assessment.getId(),
                jobRole.getId(),
                jobRole.getCode(),
                jobRole.getName(),
                assessment.getStatus(),
                assessment.getTotalQuestions(),
                assessment.getCorrectAnswers(),
                incorrectAnswers,
                assessment.getScorePercentage(),
                assessment.getStartedAt(),
                assessment.getSubmittedAt()
        );
    }
}