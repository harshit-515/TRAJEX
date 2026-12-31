package com.trajex.backend.assessment;

import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "assessments")
public class Assessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_role_id", nullable = false)
    private JobRole jobRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AssessmentStatus status = AssessmentStatus.IN_PROGRESS;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions;

    @Column(name = "correct_answers")
    private Integer correctAnswers;

    @Column(name = "score_percentage", precision = 5, scale = 2)
    private BigDecimal scorePercentage;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public enum AssessmentStatus {
        IN_PROGRESS,
        COMPLETED,
        ABANDONED
    }

    protected Assessment() {
    }

    public Assessment(
            User user,
            JobRole jobRole,
            Integer totalQuestions) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required"
            );
        }

        if (jobRole == null) {
            throw new IllegalArgumentException(
                    "Job role is required"
            );
        }

        if (totalQuestions == null || totalQuestions <= 0) {
            throw new IllegalArgumentException(
                    "Total questions must be greater than zero"
            );
        }

        this.user = user;
        this.jobRole = jobRole;
        this.totalQuestions = totalQuestions;
        this.status = AssessmentStatus.IN_PROGRESS;
        this.startedAt = Instant.now();
    }

    // Complete the assessment
    public void completeAssessment(int correctAnswers) {

        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Assessment is not in progress"
            );
        }

        if (correctAnswers < 0 || correctAnswers > totalQuestions) {
            throw new IllegalArgumentException(
                    "Invalid number of correct answers"
            );
        }

        this.correctAnswers = correctAnswers;

        this.scorePercentage = BigDecimal
                .valueOf(correctAnswers)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        BigDecimal.valueOf(totalQuestions),
                        2,
                        RoundingMode.HALF_UP
                );

        this.status = AssessmentStatus.COMPLETED;
        this.submittedAt = Instant.now();
    }

    // Abandon an unfinished assessment
    public void abandonAssessment() {

        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException(
                    "Assessment is not in progress"
            );
        }

        this.status = AssessmentStatus.ABANDONED;
    }

    // Check whether assessment is in progress
    public boolean isInProgress() {
        return this.status == AssessmentStatus.IN_PROGRESS;
    }

    // Check whether assessment is completed
    public boolean isCompleted() {
        return this.status == AssessmentStatus.COMPLETED;
    }

    // Getters

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public JobRole getJobRole() {
        return jobRole;
    }

    public AssessmentStatus getStatus() {
        return status;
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

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}