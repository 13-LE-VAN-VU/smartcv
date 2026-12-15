package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillSynonym;

import java.time.LocalDateTime;

public record SkillSynonymResponse(
        Long id,
        Long skillId,
        String skillName,
        String synonym,
        String normalizedValue,
        LocalDateTime createdAt
) {
    public static SkillSynonymResponse from(SkillSynonym synonym) {
        return new SkillSynonymResponse(
                synonym.getId(),
                synonym.getSkill().getId(),
                synonym.getSkill().getName(),
                synonym.getSynonym(),
                synonym.getNormalizedValue(),
                synonym.getCreatedAt()
        );
    }
}
