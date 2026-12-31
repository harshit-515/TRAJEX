package com.trajex.backend.jobrole;

import com.trajex.backend.skill.Skill;

public record RoleSkillResponse(
        Long skillId,
        String skillCode,
        String skillName,
        String description,
        Integer requiredScore
) {
    public static RoleSkillResponse fromEntity(RoleSkill roleSkill) {
        Skill skill = roleSkill.getSkill();

        return new RoleSkillResponse(
                skill.getId(),
                skill.getCode(),
                skill.getName(),
                skill.getDescription(),
                roleSkill.getRequiredScore()
        );
    }
}