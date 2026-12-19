package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.account.UserStatus;
import jakarta.validation.constraints.NotNull;

public record AdminUserStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        UserStatus status
) {
}
