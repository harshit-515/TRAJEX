package com.trajex.backend.roadmap;

import com.trajex.backend.skill.Skill;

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
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "roadmap_steps",
    uniqueConstraints = {

        @UniqueConstraint(
            name = "uq_roadmap_step_order",
            columnNames = {
                "roadmap_id",
                "step_order"
            }
        ),

        @UniqueConstraint(
            name = "uq_roadmap_step_skill",
            columnNames = {
                "roadmap_id",
                "skill_id"
            }
        )
    }
)
public class RoadmapStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "roadmap_id",
        nullable = false,
        updatable = false
    )
    private Roadmap roadmap;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "skill_id",
        updatable = false
    )
    private Skill skill;

    @Column(
        name = "step_order",
        nullable = false
    )
    private Integer stepOrder;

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
        name = "priority",
        nullable = false,
        length = 20
    )
    private StepPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 20
    )
    private StepStatus status = StepStatus.NOT_STARTED;

    @Column(
        name = "estimated_days",
        nullable = false
    )
    private Integer estimatedDays;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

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

    @Version
    @Column(
        name = "version",
        nullable = false
    )
    private Long version;

    // ==========================================
    // STEP PRIORITY
    // ==========================================

    public enum StepPriority {
        HIGH,
        MEDIUM,
        LOW
    }

    // ==========================================
    // STEP STATUS
    // ==========================================

    public enum StepStatus {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETED
    }

    protected RoadmapStep() {
    }

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public RoadmapStep(
            Roadmap roadmap,
            Skill skill,
            Integer stepOrder,
            String title,
            String description,
            StepPriority priority,
            Integer estimatedDays) {

        if (roadmap == null) {
            throw new IllegalArgumentException(
                    "Roadmap is required"
            );
        }

        if (!roadmap.isActive()) {
            throw new IllegalStateException(
                    "Roadmap must be active"
            );
        }

        if (stepOrder == null || stepOrder <= 0) {
            throw new IllegalArgumentException(
                    "Step order must be greater than zero"
            );
        }

        if (stepOrder > roadmap.getTotalSteps()) {
            throw new IllegalArgumentException(
                    "Step order exceeds total roadmap steps"
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Step title is required"
            );
        }

        if (title.length() > 200) {
            throw new IllegalArgumentException(
                    "Step title must not exceed 200 characters"
            );
        }

        if (description != null &&
                description.length() > 2000) {

            throw new IllegalArgumentException(
                    "Description must not exceed 2000 characters"
            );
        }

        if (priority == null) {
            throw new IllegalArgumentException(
                    "Step priority is required"
            );
        }

        if (estimatedDays == null || estimatedDays <= 0) {
            throw new IllegalArgumentException(
                    "Estimated days must be greater than zero"
            );
        }

        this.roadmap = roadmap;
        this.skill = skill;
        this.stepOrder = stepOrder;
        this.title = title.trim();
        this.description = description;
        this.priority = priority;
        this.estimatedDays = estimatedDays;
        this.status = StepStatus.NOT_STARTED;
    }

    // ==========================================
    // START ROADMAP STEP
    // ==========================================

    public void startStep() {

        if (!roadmap.isActive()) {

            throw new IllegalStateException(
                    "Roadmap is not active"
            );
        }

        if (this.status != StepStatus.NOT_STARTED) {

            throw new IllegalStateException(
                    "Step has already been started or completed"
            );
        }

        this.status = StepStatus.IN_PROGRESS;
        this.startedAt = Instant.now();
    }

    // ==========================================
    // COMPLETE ROADMAP STEP
    // ==========================================

    public void completeStep() {

        if (!roadmap.isActive()) {

            throw new IllegalStateException(
                    "Roadmap is not active"
            );
        }

        if (this.status != StepStatus.IN_PROGRESS) {

            throw new IllegalStateException(
                    "Step must be in progress before completion"
            );
        }

        this.status = StepStatus.COMPLETED;
        this.completedAt = Instant.now();
    }

    // ==========================================
    // CHECK STEP STATUS
    // ==========================================

    public boolean isNotStarted() {
        return this.status == StepStatus.NOT_STARTED;
    }

    public boolean isInProgress() {
        return this.status == StepStatus.IN_PROGRESS;
    }

    public boolean isCompleted() {
        return this.status == StepStatus.COMPLETED;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public Roadmap getRoadmap() {
        return roadmap;
    }

    public Skill getSkill() {
        return skill;
    }

    public Integer getStepOrder() {
        return stepOrder;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public StepPriority getPriority() {
        return priority;
    }

    public StepStatus getStatus() {
        return status;
    }

    public Integer getEstimatedDays() {
        return estimatedDays;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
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