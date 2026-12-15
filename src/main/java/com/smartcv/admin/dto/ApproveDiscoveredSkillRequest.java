package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApproveDiscoveredSkillRequest(
        @NotNull SkillType skillType,
        @Size(max = 2000) String description,
        @Size(max = 1000) String reviewNote
) {
}
