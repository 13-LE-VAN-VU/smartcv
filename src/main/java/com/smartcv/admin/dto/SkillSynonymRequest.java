package com.smartcv.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SkillSynonymRequest(
        @NotBlank(message = "Tên đồng nghĩa không được để trống")
        @Size(max = 255, message = "Tên đồng nghĩa tối đa 255 ký tự")
        String synonym
) {
}
