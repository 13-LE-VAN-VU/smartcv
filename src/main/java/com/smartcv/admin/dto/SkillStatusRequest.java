package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillStatus;
import jakarta.validation.constraints.NotNull;

public record SkillStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        SkillStatus status
) {
}
