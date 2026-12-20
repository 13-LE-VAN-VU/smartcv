package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import jakarta.validation.constraints.NotNull;

public record SkillRelationshipStatusRequest(
        @NotNull SkillRelationshipStatus status
) {
}
