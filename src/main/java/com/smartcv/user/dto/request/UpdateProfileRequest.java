package com.smartcv.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request chỉ cho phép thay đổi họ và tên của tài khoản hiện tại. */
public record UpdateProfileRequest(
        @NotBlank(message = "Họ và tên không được để trống")
        @Size(max = 100, message = "Họ và tên không được vượt quá 100 ký tự")
        String fullName
) {
    public UpdateProfileRequest {
        if (fullName != null) {
            fullName = fullName.trim();
        }
    }
}
