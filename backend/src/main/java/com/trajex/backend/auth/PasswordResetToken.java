package com.trajex.backend.auth;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.trajex.backend.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id",
                nullable = false,
                updatable = false)
    private User user;

    @JsonIgnore
    @Column(name = "token_hash",
            nullable = false,
            unique = true,
            length = 64,
            updatable = false)
    private String tokenHash;

    @Column(name = "expires_at",
            nullable = false,
            updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at",
            nullable = false,
            updatable = false)
    private Instant createdAt;

    public PasswordResetToken() {
    }

    public PasswordResetToken(
            User user,
            String tokenHash,
            Instant expiresAt) {

        this.user = user;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    protected void onCreate() {

        this.createdAt = Instant.now();
    }

    public Long getId() {

        return id;
    }

    public User getUser() {

        return user;
    }

    public String getTokenHash() {

        return tokenHash;
    }

    public Instant getExpiresAt() {

        return expiresAt;
    }

    public Instant getUsedAt() {

        return usedAt;
    }

    public Instant getCreatedAt() {

        return createdAt;
    }

    @JsonIgnore
    public boolean isExpired() {

        return expiresAt == null ||
                !Instant.now().isBefore(expiresAt);
    }

    @JsonIgnore
    public boolean isUsed() {

        return usedAt != null;
    }

    @JsonIgnore
    public boolean isValid() {

        return !isUsed() && !isExpired();
    }

    public void markAsUsed() {

        if (usedAt == null) {
            this.usedAt = Instant.now();
        }
    }

    @Override
    public String toString() {

        return "PasswordResetToken[id=" + id
                + ", tokenHash=REDACTED"
                + ", user=REDACTED]";
    }
}