package com.smartcv.analysis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu đầu vào khi người dùng yêu cầu phân tích CV.
 *
 * User ID không nhận từ Request vì được lấy từ phiên đăng nhập.
 */
public record AnalysisCreateRequest(

        @NotNull(message = "CV ID không được để trống")
        @Positive(message = "CV ID phải lớn hơn 0")
        Long cvId,

        @NotBlank(message = "Job Title không được để trống")
        @Size(max = 255, message = "Job Title không được vượt quá 255 ký tự")
        String jobTitle,

        @NotBlank(message = "Job Description không được để trống")
        String jdContent

) {

    public AnalysisCreateRequest {
        if (jobTitle != null) {
            jobTitle = jobTitle.trim();
        }
    }
}
