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

import java.net.URI;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "learning_resources",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_learning_resource_skill_url",
            columnNames = {
                "skill_id",
                "url"
            }
        )
    }
)
public class LearningResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "skill_id",
        nullable = false,
        updatable = false
    )
    private Skill skill;

    @Column(
        name = "title",
        nullable = false,
        length = 250
    )
    private String title;

    @Column(
        name = "description",
        length = 2000
    )
    private String description;

    @Column(
        name = "url",
        nullable = false,
        length = 2000
    )
    private String url;

    @Column(
        name = "platform",
        nullable = false,
        length = 100
    )
    private String platform;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "resource_type",
        nullable = false,
        length = 30
    )
    private ResourceType resourceType;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "difficulty",
        nullable = false,
        length = 20
    )
    private Difficulty difficulty;

    @Column(
        name = "is_free",
        nullable = false
    )
    private boolean free = true;

    @Column(
        name = "is_active",
        nullable = false
    )
    private boolean active = true;

    @Column(
        name = "display_order",
        nullable = false
    )
    private Integer displayOrder;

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
    // RESOURCE TYPES
    // ==========================================

    public enum ResourceType {
        VIDEO,
        ARTICLE,
        DOCUMENTATION,
        COURSE,
        PRACTICE,
        PROJECT
    }

    // ==========================================
    // DIFFICULTY LEVELS
    // ==========================================

    public enum Difficulty {
        BEGINNER,
        INTERMEDIATE,
        ADVANCED
    }

    protected LearningResource() {
    }

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public LearningResource(
            Skill skill,
            String title,
            String description,
            String url,
            String platform,
            ResourceType resourceType,
            Difficulty difficulty,
            boolean free,
            Integer displayOrder) {

        if (skill == null) {
            throw new IllegalArgumentException(
                    "Skill is required"
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Resource title is required"
            );
        }

        if (title.length() > 250) {
            throw new IllegalArgumentException(
                    "Title must not exceed 250 characters"
            );
        }

        if (description != null &&
                description.length() > 2000) {

            throw new IllegalArgumentException(
                    "Description must not exceed 2000 characters"
            );
        }

        validateUrl(url);

        if (platform == null || platform.isBlank()) {
            throw new IllegalArgumentException(
                    "Platform is required"
            );
        }

        if (platform.length() > 100) {
            throw new IllegalArgumentException(
                    "Platform must not exceed 100 characters"
            );
        }

        if (resourceType == null) {
            throw new IllegalArgumentException(
                    "Resource type is required"
            );
        }

        if (difficulty == null) {
            throw new IllegalArgumentException(
                    "Difficulty level is required"
            );
        }

        if (displayOrder == null || displayOrder <= 0) {
            throw new IllegalArgumentException(
                    "Display order must be greater than zero"
            );
        }

        this.skill = skill;
        this.title = title.trim();
        this.description = description;
        this.url = url.trim();
        this.platform = platform.trim();
        this.resourceType = resourceType;
        this.difficulty = difficulty;
        this.free = free;
        this.displayOrder = displayOrder;
        this.active = true;
    }

    // ==========================================
    // VALIDATE RESOURCE URL
    // ==========================================

    private static void validateUrl(String url) {

        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                    "Resource URL is required"
            );
        }

        if (url.length() > 2000) {
            throw new IllegalArgumentException(
                    "URL must not exceed 2000 characters"
            );
        }

        URI uri;

        try {
            uri = URI.create(url.trim());

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid resource URL"
            );
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null) {

            throw new IllegalArgumentException(
                    "A valid HTTPS resource URL is required"
            );
        }
    }

    // ==========================================
    // ACTIVATE RESOURCE
    // ==========================================

    public void activateResource() {
        this.active = true;
    }

    // ==========================================
    // DEACTIVATE RESOURCE
    // ==========================================

    public void deactivateResource() {
        this.active = false;
    }

    // ==========================================
    // UPDATE DISPLAY ORDER
    // ==========================================

    public void updateDisplayOrder(Integer displayOrder) {

        if (displayOrder == null || displayOrder <= 0) {

            throw new IllegalArgumentException(
                    "Display order must be greater than zero"
            );
        }

        this.displayOrder = displayOrder;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public Skill getSkill() {
        return skill;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUrl() {
        return url;
    }

    public String getPlatform() {
        return platform;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public boolean isFree() {
        return free;
    }

    public boolean isActive() {
        return active;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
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