package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillRelationship;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;

import java.time.LocalDateTime;

public record SkillRelationshipResponse(
        Long id,
        Long requiredSkillId,
        String requiredSkillName,
        Long candidateSkillId,
        String candidateSkillName,
        String relationshipType,
        String rationale,
        Integer priority,
        SkillRelationshipStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static SkillRelationshipResponse from(SkillRelationship relationship) {
        return new SkillRelationshipResponse(
                relationship.getId(),
                relationship.getRequiredSkill().getId(),
                relationship.getRequiredSkill().getName(),
                relationship.getCandidateSkill().getId(),
                relationship.getCandidateSkill().getName(),
                relationship.getRelationshipType(),
                relationship.getRationale(),
                relationship.getPriority().intValue(),
                relationship.getStatus(),
                relationship.getCreatedAt(),
                relationship.getUpdatedAt()
        );
    }
}
