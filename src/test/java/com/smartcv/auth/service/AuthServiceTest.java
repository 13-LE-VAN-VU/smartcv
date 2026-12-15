package com.smartcv.auth.service;

import com.smartcv.auth.dto.request.LoginRequest;
import com.smartcv.persistence.repository.account.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private AuthenticationManager authenticationManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        authenticationManager = mock(AuthenticationManager.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        SecurityContextRepository contextRepository = mock(SecurityContextRepository.class);
        SessionAuthenticationStrategy sessionStrategy = mock(SessionAuthenticationStrategy.class);

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                authenticationManager,
                contextRepository,
                sessionStrategy
        );
    }

    @Test
    void loginRejectsPasswordShorterThanEightCharacters() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(
                        new LoginRequest("testuser", "short"),
                        new MockHttpServletRequest(),
                        new MockHttpServletResponse()
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void loginRejectsPasswordLongerThanBcryptByteLimit() {
        String password = "a".repeat(73);
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(
                        new LoginRequest("testuser", password),
                        new MockHttpServletRequest(),
                        new MockHttpServletResponse()
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void loginRejectsUnicodePasswordExceedingBcryptUtf8ByteLimit() {
        String password = "😀".repeat(19); // 19 code points, 76 UTF-8 bytes.
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(
                        new LoginRequest("testuser", password),
                        new MockHttpServletRequest(),
                        new MockHttpServletResponse()
                )
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(authenticationManager);
    }
}
