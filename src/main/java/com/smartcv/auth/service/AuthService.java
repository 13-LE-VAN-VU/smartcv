
package com.smartcv.auth.service;

import com.smartcv.auth.dto.request.LoginRequest;
import com.smartcv.auth.dto.request.RegisterRequest;
import com.smartcv.auth.dto.response.LoginResponse;
import com.smartcv.auth.dto.response.RegisterResponse;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.repository.account.UserRepository;

import com.smartcv.security.CustomUserDetails;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_BCRYPT_BYTES = 72;

    private static final int MAX_USERNAME_LENGTH = 30;
    private static final int MIN_USERNAME_LENGTH = 4;

    private static final String USERNAME_REGEX = "^[a-z0-9._]{4,30}$";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            SessionAuthenticationStrategy sessionAuthenticationStrategy
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
    }

    /**
     * Đăng ký tài khoản và tự động đăng nhập.
     */
    @Transactional
    public RegisterResponse register(
            RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        String fullName = request.fullName().trim();
        String email = request.email();
        String password = request.password();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email đã được sử dụng"
            );
        }

        validatePassword(password);

        String localPart = email.substring(0, email.indexOf('@'));
        String username = generateUsername(localPart);

        String passwordHash = passwordEncoder.encode(password);

        User user = new User(
                fullName,
                username,
                email,
                passwordHash
        );

        User savedUser = userRepository.save(user);

        authenticateAndSaveSession(
                username,
                password,
                httpRequest,
                httpResponse
        );

        return RegisterResponse.from(savedUser);
    }

    /**
     * Đăng nhập bằng username hoặc email.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(
            LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        String identifier = request.identifier();
        String password = request.password();

        validatePassword(password);

        Authentication authentication = authenticateAndSaveSession(
                identifier,
                password,
                httpRequest,
                httpResponse
        );

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        User user = userRepository.findById(userDetails.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Thông tin đăng nhập không hợp lệ"
                ));

        return LoginResponse.from(user);
    }

    /**
     * Xác thực và lưu SecurityContext vào Session.
     */
    private Authentication authenticateAndSaveSession(
            String identifier,
            String password,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        Authentication authentication =
                authenticationManager.authenticate(
                        UsernamePasswordAuthenticationToken.unauthenticated(
                                identifier,
                                password
                        )
                );

        // Đảm bảo HTTP Session tồn tại trước khi đổi Session ID.
        httpRequest.getSession(true);

        // Áp dụng Session Fixation Protection và CSRF rotation.
        sessionAuthenticationStrategy.onAuthentication(
                authentication,
                httpRequest,
                httpResponse
        );

        // Tạo SecurityContext mới.
        SecurityContext securityContext =
                SecurityContextHolder.createEmptyContext();

        securityContext.setAuthentication(authentication);

        SecurityContextHolder.setContext(securityContext);

        // Lưu SecurityContext vào HTTP Session.
        securityContextRepository.saveContext(
                securityContext,
                httpRequest,
                httpResponse
        );

        return authentication;
    }

    /**
     * Kiểm tra chính sách mật khẩu.
     */
    private void validatePassword(String password) {

        int characterCount = password.codePointCount(
                0,
                password.length()
        );

        if (characterCount < MIN_PASSWORD_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu phải có ít nhất 8 ký tự"
            );
        }

        int byteCount = password.getBytes(StandardCharsets.UTF_8).length;

        if (byteCount > MAX_BCRYPT_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu không được vượt quá 72 byte UTF-8"
            );
        }
    }

    /**
     * Tạo username từ phần trước @ của email.
     */
    private String generateUsername(String localPart) {

        if (!localPart.matches(USERNAME_REGEX)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phần trước @ của email phải có từ 4 đến 30 ký tự "
                            + "và chỉ chứa chữ thường, chữ số, dấu chấm "
                            + "hoặc gạch dưới"
            );
        }

        if (!userRepository.existsByUsernameIgnoreCase(localPart)) {
            return localPart;
        }

        long suffix = 1;

        while (true) {

            String suffixText = String.valueOf(suffix);

            int availableLength =
                    MAX_USERNAME_LENGTH - suffixText.length();

            if (availableLength < MIN_USERNAME_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Không thể tạo username khả dụng"
                );
            }

            String baseUsername = localPart.substring(
                    0,
                    Math.min(localPart.length(), availableLength)
            );

            String candidate = baseUsername + suffixText;

            if (!userRepository.existsByUsernameIgnoreCase(candidate)) {
                return candidate;
            }

            suffix++;
        }
    }
}
