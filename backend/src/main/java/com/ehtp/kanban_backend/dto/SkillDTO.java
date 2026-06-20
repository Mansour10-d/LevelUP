package com.ehtp.kanban_backend.dto;

import com.ehtp.kanban_backend.model.Skill;

public record SkillDTO(Long id, String name) {
    public static SkillDTO from(Skill skill) {
        return new SkillDTO(skill.getId(), skill.getName());
    }
}
