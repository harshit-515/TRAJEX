package com.trajex.backend.user;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.trajex.backend.jobrole.JobRole;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    // ==================================================
    // 1. User roles
    // ==================================================

    public enum Role {
        USER,
        ADMIN
    }

    // ==================================================
    // 2. Primary key
    // ==================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==================================================
    // 3. User information
    // ==================================================

    @Column(name = "full_name",
            nullable = false,
            length = 100)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    // ==================================================
    // 4. Password security
    // ==================================================

    @JsonIgnore
    @Column(name = "password_hash",
            nullable = false,
            length = 255)
    private String passwordHash;

    // ==================================================
    // 5. JWT token version
    // ==================================================

    @JsonIgnore
    @Column(name = "token_version",
            nullable = false,
            insertable = false,
            updatable = false)
    private long tokenVersion;

    // ==================================================
    // 6. User role
    // ==================================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.USER;

    // ==================================================
    // 7. Target job role
    // ==================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_job_role_id")
    private JobRole targetJobRole;

    // ==================================================
    // 8. Account status
    // ==================================================

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    // ==================================================
    // 9. Audit timestamps
    // ==================================================

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ==================================================
    // 10. Constructors
    // ==================================================

    public User() {
    }

    public User(
            String fullName,
            String email,
            String passwordHash) {

        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    // ==================================================
    // 11. Entity lifecycle
    // ==================================================

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    // ==================================================
    // 12. User ID
    // ==================================================

    public Long getId() {
        return id;
    }

    // ==================================================
    // 13. Full name
    // ==================================================

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    // ==================================================
    // 14. Email
    // ==================================================

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // ==================================================
    // 15. Password hash
    // ==================================================

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    // ==================================================
    // 16. JWT token version
    // ==================================================

    public long getTokenVersion() {
        return tokenVersion;
    }

    // ==================================================
    // 17. User role
    // ==================================================

    public Role getRole() {
        return role;
    }

    // ==================================================
    // 18. Target job role
    // ==================================================

    public JobRole getTargetJobRole() {
        return targetJobRole;
    }

    public void setTargetJobRole(JobRole targetJobRole) {
        this.targetJobRole = targetJobRole;
    }

    // ==================================================
    // 19. Account status
    // ==================================================

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    // ==================================================
    // 20. Audit timestamps
    // ==================================================

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}