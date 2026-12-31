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

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(
    name = "question_options",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_question_option_order",
            columnNames = {"question_id", "option_order"}
        )
    }
)
public class QuestionOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "option_text", nullable = false, length = 1000)
    private String optionText;

    @Column(name = "option_order", nullable = false)
    private Integer optionOrder;

    @JsonIgnore
    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    public QuestionOption() {
    }

    public QuestionOption(
            Question question,
            String optionText,
            Integer optionOrder,
            boolean correct) {

        this.question = question;
        this.optionText = optionText;
        this.optionOrder = optionOrder;
        this.correct = correct;
    }

    public Long getId() {
        return id;
    }

    public Question getQuestion() {
        return question;
    }

    public void setQuestion(Question question) {
        this.question = question;
    }

    public String getOptionText() {
        return optionText;
    }

    public void setOptionText(String optionText) {
        this.optionText = optionText;
    }

    public Integer getOptionOrder() {
        return optionOrder;
    }

    public void setOptionOrder(Integer optionOrder) {
        this.optionOrder = optionOrder;
    }

    @JsonIgnore
    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
}