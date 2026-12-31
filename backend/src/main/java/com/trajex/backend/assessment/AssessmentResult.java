package com.trajex.backend.assessment;

import com.trajex.backend.skill.Skill;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(
    name = "assessment_results",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_assessment_result_skill",
            columnNames = {
                "assessment_id",
                "skill_id"
            }
        )
    }
)
public class AssessmentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "assessment_id",
        nullable = false,
        updatable = false
    )
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "skill_id",
        nullable = false,
        updatable = false
    )
    private Skill skill;

    @Column(
        name = "total_questions",
        nullable = false,
        updatable = false
    )
    private Integer totalQuestions;

    @Column(
        name = "correct_answers",
        nullable = false,
        updatable = false
    )
    private Integer correctAnswers;

    @Column(
        name = "score_percentage",
        nullable = false,
        precision = 5,
        scale = 2,
        updatable = false
    )
    private BigDecimal scorePercentage;

    @CreationTimestamp
    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    protected AssessmentResult() {
    }

    public AssessmentResult(
            Assessment assessment,
            Skill skill,
            Integer totalQuestions,
            Integer correctAnswers) {

        if (assessment == null) {
            throw new IllegalArgumentException(
                    "Assessment is required"
            );
        }

        if (skill == null) {
            throw new IllegalArgumentException(
                    "Skill is required"
            );
        }

        if (!assessment.isCompleted()) {
            throw new IllegalStateException(
                    "Assessment must be completed"
            );
        }

        if (totalQuestions == null || totalQuestions <= 0) {
            throw new IllegalArgumentException(
                    "Total questions must be greater than zero"
            );
        }

        if (totalQuestions > assessment.getTotalQuestions()) {
            throw new IllegalArgumentException(
                    "Skill question count exceeds assessment total"
            );
        }

        if (correctAnswers == null ||
                correctAnswers < 0 ||
                correctAnswers > totalQuestions) {

            throw new IllegalArgumentException(
                    "Invalid number of correct answers"
            );
        }

        this.assessment = assessment;
        this.skill = skill;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;

        this.scorePercentage = BigDecimal
                .valueOf(correctAnswers)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalQuestions),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    public Long getId() {
        return id;
    }

    public Assessment getAssessment() {
        return assessment;
    }

    public Skill getSkill() {
        return skill;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public Integer getCorrectAnswers() {
        return correctAnswers;
    }

    public BigDecimal getScorePercentage() {
        return scorePercentage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}