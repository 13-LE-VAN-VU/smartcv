package com.smartcv.auth.dto.response;

import com.smartcv.security.CustomUserDetails;

public record CurrentUserResponse(
        Long id,
        String username,
        String email,
        String role
) {

    public static CurrentUserResponse from(CustomUserDetails userDetails) {
        return new CurrentUserResponse(
                userDetails.getUserId(),
                userDetails.getUsername(),
                userDetails.getEmail(),
                userDetails.getRole()
        );
    }
}