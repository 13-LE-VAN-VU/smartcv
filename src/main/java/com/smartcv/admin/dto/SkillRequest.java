package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.skill.SkillType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SkillRequest(
        @NotBlank(message = "Tên kỹ năng không được để trống")
        @Size(max = 255, message = "Tên kỹ năng tối đa 255 ký tự")
        String name,

        @NotNull(message = "Loại kỹ năng không được để trống")
        SkillType type,

        String description
) {
}
