package com.smartcv.auth.dto.response;

import com.smartcv.persistence.entity.account.User;

public record CurrentUserResponse(
        Long id,
        String fullName,
        String username,
        String email,
        String role
) {
    public static CurrentUserResponse from(User user) {
        return new CurrentUserResponse(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
