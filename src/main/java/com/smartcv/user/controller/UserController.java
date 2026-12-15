package com.smartcv.user.controller;

import com.smartcv.auth.dto.response.CurrentUserResponse;
import com.smartcv.security.CustomUserDetails;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    /**
     * Lấy thông tin người dùng đang đăng nhập.
     */
    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            Authentication authentication
    ) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        CurrentUserResponse response =
                CurrentUserResponse.from(userDetails);

        return ResponseEntity.ok(response);
    }
}