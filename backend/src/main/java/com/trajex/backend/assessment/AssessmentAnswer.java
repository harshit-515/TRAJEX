package com.trajex.backend.assessment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(
    name = "assessment_answers",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_assessment_answer_question",
            columnNames = {"assessment_question_id"}
        )
    }
)
public class AssessmentAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "assessment_question_id",
        nullable = false,
        updatable = false
    )
    private AssessmentQuestion assessmentQuestion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "selected_option_id",
        nullable = false,
        updatable = false
    )
    private QuestionOption selectedOption;

    @JsonIgnore
    @Column(
        name = "is_correct",
        nullable = false,
        updatable = false
    )
    private boolean correct;

    @CreationTimestamp
    @Column(
        name = "answered_at",
        nullable = false,
        updatable = false
    )
    private Instant answeredAt;

    protected AssessmentAnswer() {
    }

    public AssessmentAnswer(
            AssessmentQuestion assessmentQuestion,
            QuestionOption selectedOption) {

        if (assessmentQuestion == null) {
            throw new IllegalArgumentException(
                    "Assessment question is required"
            );
        }

        if (selectedOption == null) {
            throw new IllegalArgumentException(
                    "Selected option is required"
            );
        }

        if (!assessmentQuestion.getAssessment().isInProgress()) {
            throw new IllegalStateException(
                    "Assessment must be in progress"
            );
        }

        Long questionId = assessmentQuestion
                .getQuestion()
                .getId();

        Long optionQuestionId = selectedOption
                .getQuestion()
                .getId();

        if (questionId == null ||
                !questionId.equals(optionQuestionId)) {

            throw new IllegalArgumentException(
                    "Selected option does not belong to this question"
            );
        }

        this.assessmentQuestion = assessmentQuestion;
        this.selectedOption = selectedOption;
        this.correct = selectedOption.isCorrect();
    }

    public Long getId() {
        return id;
    }

    public AssessmentQuestion getAssessmentQuestion() {
        return assessmentQuestion;
    }

    public QuestionOption getSelectedOption() {
        return selectedOption;
    }

    @JsonIgnore
    public boolean isCorrect() {
        return correct;
    }

    public Instant getAnsweredAt() {
        return answeredAt;
    }
}