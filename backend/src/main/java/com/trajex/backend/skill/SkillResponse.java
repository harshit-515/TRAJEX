package com.trajex.backend.skill;

public record SkillResponse(
        Long id,
        String code,
        String name,
        String description
) {
    public static SkillResponse fromEntity(Skill skill) {
        return new SkillResponse(
                skill.getId(),
                skill.getCode(),
                skill.getName(),
                skill.getDescription()
        );
    }
}