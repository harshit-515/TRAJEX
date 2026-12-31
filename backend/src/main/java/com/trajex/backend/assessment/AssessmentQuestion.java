package com.trajex.backend.assessment;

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

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(
    name = "assessment_questions",
    uniqueConstraints = {

        @UniqueConstraint(
            name = "uq_assessment_question",
            columnNames = {
                "assessment_id",
                "question_id"
            }
        ),

        @UniqueConstraint(
            name = "uq_assessment_question_order",
            columnNames = {
                "assessment_id",
                "question_order"
            }
        )
    }
)
public class AssessmentQuestion {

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
        name = "question_id",
        nullable = false,
        updatable = false
    )
    private Question question;

    @Column(
        name = "question_order",
        nullable = false,
        updatable = false
    )
    private Integer questionOrder;

    @CreationTimestamp
    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    protected AssessmentQuestion() {
    }

    public AssessmentQuestion(
            Assessment assessment,
            Question question,
            Integer questionOrder) {

        if (assessment == null) {
            throw new IllegalArgumentException(
                    "Assessment is required"
            );
        }

        if (question == null) {
            throw new IllegalArgumentException(
                    "Question is required"
            );
        }

        if (questionOrder == null || questionOrder <= 0) {
            throw new IllegalArgumentException(
                    "Question order must be greater than zero"
            );
        }

        if (questionOrder > assessment.getTotalQuestions()) {
            throw new IllegalArgumentException(
                    "Question order exceeds total questions"
            );
        }

        if (!assessment.isInProgress()) {
            throw new IllegalStateException(
                    "Assessment must be in progress"
            );
        }

        if (!question.isActive()) {
            throw new IllegalArgumentException(
                    "Question must be active"
            );
        }

        this.assessment = assessment;
        this.question = question;
        this.questionOrder = questionOrder;
    }

    public Long getId() {
        return id;
    }

    public Assessment getAssessment() {
        return assessment;
    }

    public Question getQuestion() {
        return question;
    }

    public Integer getQuestionOrder() {
        return questionOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}