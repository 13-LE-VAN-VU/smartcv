package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import com.smartcv.persistence.entity.skill.SkillType;

import java.time.LocalDateTime;

public record DiscoveredSkillResponse(
        Long id,
        String skillName,
        String normalizedName,
        SuggestedSkillType suggestedType,
        DiscoveredSkillStatus status,
        Long occurrenceCount,
        LocalDateTime firstSeenAt,
        LocalDateTime lastSeenAt,
        String reviewNote,
        Long resolvedSkillId,
        String resolvedSkillName,
        SkillType resolvedSkillType
) {
    public static DiscoveredSkillResponse from(DiscoveredSkill entity) {
        return new DiscoveredSkillResponse(
                entity.getId(), entity.getSkillName(), entity.getNormalizedName(),
                entity.getSuggestedType(), entity.getStatus(), entity.getOccurrenceCount(),
                entity.getFirstSeenAt(), entity.getLastSeenAt(), entity.getReviewNote(),
                entity.getResolvedSkill() == null ? null : entity.getResolvedSkill().getId(),
                entity.getResolvedSkill() == null ? null : entity.getResolvedSkill().getName(),
                entity.getResolvedSkill() == null ? null : entity.getResolvedSkill().getType()
        );
    }
}
