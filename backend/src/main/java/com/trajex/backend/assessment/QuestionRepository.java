package com.trajex.backend.assessment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository
        extends JpaRepository<Question, Long> {

    // Find all active questions
    List<Question> findByActiveTrueOrderByIdAsc();

    // Find an active question by ID
    Optional<Question> findByIdAndActiveTrue(Long id);

    // Find active questions by skill ID
    List<Question> findBySkill_IdAndActiveTrueOrderByIdAsc(
            Long skillId
    );

    // Find active questions by skill and difficulty
    List<Question> findBySkill_IdAndDifficultyAndActiveTrue(
            Long skillId,
            Question.Difficulty difficulty
    );

    // Count active questions for a skill
    long countBySkill_IdAndActiveTrue(Long skillId);

    // Count active questions by skill and difficulty
    long countBySkill_IdAndDifficultyAndActiveTrue(
            Long skillId,
            Question.Difficulty difficulty
    );

    // Fetch random active questions for a skill
    @Query(value = """
            SELECT *
            FROM questions
            WHERE skill_id = :skillId
              AND is_active = TRUE
            ORDER BY RANDOM()
            LIMIT :questionCount
            """, nativeQuery = true)
    List<Question> findRandomQuestionsBySkillId(
            @Param("skillId") Long skillId,
            @Param("questionCount") int questionCount
    );

    // Fetch random active questions by skill and difficulty
    @Query(value = """
            SELECT *
            FROM questions
            WHERE skill_id = :skillId
              AND difficulty = :difficulty
              AND is_active = TRUE
            ORDER BY RANDOM()
            LIMIT :questionCount
            """, nativeQuery = true)
    List<Question> findRandomQuestionsBySkillAndDifficulty(
            @Param("skillId") Long skillId,
            @Param("difficulty") String difficulty,
            @Param("questionCount") int questionCount
    );
}