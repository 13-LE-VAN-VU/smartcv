
package com.smartcv.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @NotBlank(message = "Username hoặc email không được để trống")
        String identifier,

        @NotBlank(message = "Mật khẩu không được để trống")
        String password

) {
    public LoginRequest {
        if (identifier != null) {
            identifier = identifier.trim();
        }
    }
}
