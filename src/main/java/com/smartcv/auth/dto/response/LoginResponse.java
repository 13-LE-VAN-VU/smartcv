
package com.smartcv.auth.dto.response;

import com.smartcv.persistence.entity.account.User;

public record LoginResponse(
        Long id,
        String fullName,
        String username,
        String email,
        String role
) {

    public static LoginResponse from(User user) {
        return new LoginResponse(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
