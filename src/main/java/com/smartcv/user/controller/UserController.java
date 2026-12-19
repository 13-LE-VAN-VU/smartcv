package com.smartcv.user.controller;

import com.smartcv.auth.dto.response.CurrentUserResponse;
import com.smartcv.security.CustomUserDetails;
import com.smartcv.user.dto.request.UpdateProfileRequest;
import com.smartcv.user.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class    UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Lấy thông tin mới nhất của người dùng đang đăng nhập. */
    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(
            Authentication authentication
    ) {
        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                userService.getCurrentUser(userDetails.getUserId())
        );
    }

    /** Chỉ cập nhật fullName của chính tài khoản đang đăng nhập. */
    @PutMapping("/me")
    public ResponseEntity<CurrentUserResponse> updateCurrentUser(
            Authentication authentication,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                userService.updateFullName(userDetails.getUserId(), request)
        );
    }
}
