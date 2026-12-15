package com.smartcv.auth.dto.response;

import com.smartcv.persistence.entity.account.User;

public record RegisterResponse(
        Long id,
        String fullName,
        String username,
        String email,
        String role,
        String status
) {
    public static RegisterResponse from(User user) {
        return new RegisterResponse(
                user.getId(),
                user.getFullName(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                user.getStatus().name()
        );
    }
}