package com.trajex.backend.jobrole;

public record JobRoleResponse(
        Long id,
        String code,
        String name,
        String description
) {
    public static JobRoleResponse fromEntity(JobRole jobRole) {
        return new JobRoleResponse(
                jobRole.getId(),
                jobRole.getCode(),
                jobRole.getName(),
                jobRole.getDescription()
        );
    }
}