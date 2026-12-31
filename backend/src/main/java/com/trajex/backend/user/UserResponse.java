package com.trajex.backend.user;

import java.time.Instant;

import com.trajex.backend.jobrole.JobRoleResponse;

public record UserResponse(
        Long userId,
        String fullName,
        String email,
        User.Role role,
        JobRoleResponse targetJobRole,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {

    public static UserResponse fromEntity(User user) {

        JobRoleResponse targetJobRole = user.getTargetJobRole() != null
                ? JobRoleResponse.fromEntity(user.getTargetJobRole())
                : null;

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                targetJobRole,
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}   