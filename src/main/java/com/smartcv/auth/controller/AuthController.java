
package com.smartcv.auth.controller;

import com.smartcv.auth.dto.request.LoginRequest;
import com.smartcv.auth.dto.request.RegisterRequest;
import com.smartcv.auth.dto.response.LoginResponse;
import com.smartcv.auth.dto.response.RegisterResponse;
import com.smartcv.auth.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    private final SecurityContextRepository securityContextRepository;

    private final CookieCsrfTokenRepository csrfTokenRepository;

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            CookieCsrfTokenRepository csrfTokenRepository
    ) {
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
        this.csrfTokenRepository = csrfTokenRepository;
    }

    /**
     * Đăng ký tài khoản và tự động đăng nhập.
     */
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        try {
            RegisterResponse response = authService.register(
                    request,
                    httpRequest,
                    httpResponse
            );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Không thể đăng nhập sau khi đăng ký"
            );
        }
    }

    /**
     * Đăng nhập bằng username hoặc email.
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        try {
            LoginResponse response = authService.login(
                    request,
                    httpRequest,
                    httpResponse
            );

            return ResponseEntity.ok(response);

        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Thông tin đăng nhập không hợp lệ"
            );
        }
    }

    /**
     * Đăng xuất và hủy HTTP Session.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {

        // Xóa SecurityContext khỏi SecurityContextHolder.
        SecurityContextHolder.clearContext();

        // Xóa SecurityContext đã lưu trong repository.
        securityContextRepository.saveContext(
                SecurityContextHolder.createEmptyContext(),
                request,
                response
        );

        // Hủy HTTP Session hiện tại.
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        // Xóa CSRF cookie.
        csrfTokenRepository.saveToken(null, request, response);

        // HTTP 204: Đăng xuất thành công, không có response body.
        return ResponseEntity.noContent().build();
    }
}
