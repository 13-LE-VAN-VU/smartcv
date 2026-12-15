package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;

import java.time.LocalDateTime;

public record SkillResponse(
        Long id,
        String name,
        SkillType type,
        SkillStatus status,
        String description,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static SkillResponse from(Skill skill) {
        return new SkillResponse(
                skill.getId(),
                skill.getName(),
                skill.getType(),
                skill.getStatus(),
                skill.getDescription(),
                skill.getCreatedAt(),
                skill.getUpdatedAt()
        );
    }
}
