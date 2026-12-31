package com.trajex.backend.roadmap;

import com.trajex.backend.assessment.Assessment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "roadmaps",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_roadmap_assessment",
            columnNames = {"assessment_id"}
        )
    }
)
public class Roadmap {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "assessment_id",
        nullable = false,
        updatable = false
    )
    private Assessment assessment;

    @Column(
        name = "title",
        nullable = false,
        length = 200
    )
    private String title;

    @Column(
        name = "description",
        length = 2000
    )
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 20
    )
    private RoadmapStatus status = RoadmapStatus.ACTIVE;

    @Column(
        name = "total_steps",
        nullable = false
    )
    private Integer totalSteps;

    @Column(
        name = "estimated_days",
        nullable = false
    )
    private Integer estimatedDays;

    @Column(
        name = "initial_readiness",
        nullable = false,
        precision = 5,
        scale = 2,
        updatable = false
    )
    private BigDecimal initialReadiness;

    @CreationTimestamp
    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @UpdateTimestamp
    @Column(
        name = "updated_at",
        nullable = false
    )
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(
        name = "version",
        nullable = false
    )
    private Long version;

    // Roadmap status
    public enum RoadmapStatus {
        ACTIVE,
        COMPLETED,
        ARCHIVED
    }

    protected Roadmap() {
    }

    public Roadmap(
            Assessment assessment,
            String title,
            String description,
            Integer totalSteps,
            Integer estimatedDays,
            BigDecimal initialReadiness) {

        if (assessment == null) {
            throw new IllegalArgumentException(
                    "Assessment is required"
            );
        }

        if (!assessment.isCompleted()) {
            throw new IllegalStateException(
                    "Assessment must be completed"
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Roadmap title is required"
            );
        }

        if (title.length() > 200) {
            throw new IllegalArgumentException(
                    "Title must not exceed 200 characters"
            );
        }

        if (description != null &&
                description.length() > 2000) {

            throw new IllegalArgumentException(
                    "Description must not exceed 2000 characters"
            );
        }

        if (totalSteps == null || totalSteps <= 0) {
            throw new IllegalArgumentException(
                    "Total steps must be greater than zero"
            );
        }

        if (estimatedDays == null || estimatedDays <= 0) {
            throw new IllegalArgumentException(
                    "Estimated days must be greater than zero"
            );
        }

        if (initialReadiness == null ||
                initialReadiness.compareTo(BigDecimal.ZERO) < 0 ||
                initialReadiness.compareTo(
                        BigDecimal.valueOf(100)
                ) > 0) {

            throw new IllegalArgumentException(
                    "Initial readiness must be between 0 and 100"
            );
        }

        this.assessment = assessment;
        this.title = title.trim();
        this.description = description;
        this.totalSteps = totalSteps;
        this.estimatedDays = estimatedDays;
        this.initialReadiness = initialReadiness;
        this.status = RoadmapStatus.ACTIVE;
    }

    // ==========================================
    // COMPLETE ROADMAP
    // ==========================================

    public void completeRoadmap() {

        if (this.status != RoadmapStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Only an active roadmap can be completed"
            );
        }

        this.status = RoadmapStatus.COMPLETED;

        this.completedAt = Instant.now();
    }

    // ==========================================
    // ARCHIVE ROADMAP
    // ==========================================

    public void archiveRoadmap() {

        if (this.status != RoadmapStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Only an active roadmap can be archived"
            );
        }

        this.status = RoadmapStatus.ARCHIVED;
    }

    // ==========================================
    // CHECK ROADMAP STATUS
    // ==========================================

    public boolean isActive() {
        return this.status == RoadmapStatus.ACTIVE;
    }

    public boolean isCompleted() {
        return this.status == RoadmapStatus.COMPLETED;
    }

    public boolean isArchived() {
        return this.status == RoadmapStatus.ARCHIVED;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public Assessment getAssessment() {
        return assessment;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public RoadmapStatus getStatus() {
        return status;
    }

    public Integer getTotalSteps() {
        return totalSteps;
    }

    public Integer getEstimatedDays() {
        return estimatedDays;
    }

    public BigDecimal getInitialReadiness() {
        return initialReadiness;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Long getVersion() {
        return version;
    }
}