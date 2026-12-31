package com.trajex.backend.roadmap;

public record LearningResourceResponse(

        Long resourceId,

        Long skillId,

        String skillName,

        String title,

        String description,

        String url,

        String platform,

        String resourceType,

        String difficulty,

        boolean free,

        Integer displayOrder

) {

    // Convert LearningResource entity into response DTO
    public static LearningResourceResponse fromEntity(
            LearningResource resource) {

        return new LearningResourceResponse(
                resource.getId(),
                resource.getSkill().getId(),
                resource.getSkill().getName(),
                resource.getTitle(),
                resource.getDescription(),
                resource.getUrl(),
                resource.getPlatform(),
                resource.getResourceType().name(),
                resource.getDifficulty().name(),
                resource.isFree(),
                resource.getDisplayOrder()
        );
    }
}