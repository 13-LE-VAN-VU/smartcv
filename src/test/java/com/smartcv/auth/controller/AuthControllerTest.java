package com.smartcv.auth.controller;

import com.smartcv.auth.dto.request.LoginRequest;
import com.smartcv.auth.dto.response.LoginResponse;
import com.smartcv.auth.service.AuthService;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.SecurityConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AuthService authService;
    @MockitoBean UserRepository userRepository;

    @Test
    void loginShouldReturnSafeUserInformation() throws Exception {
        when(authService.login(any(LoginRequest.class), any(HttpServletRequest.class),
                any(HttpServletResponse.class)))
                .thenReturn(new LoginResponse(7L, "Test User", "testuser",
                        "test@example.com", "USER"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"identifier\":\"testuser\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginShouldRejectBlankIdentifier() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"identifier\":\" \",\"password\":\"Password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginWithoutCsrfTokenShouldBeForbidden() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"identifier\":\"testuser\",\"password\":\"Password123\"}"))
                .andExpect(status().isForbidden());
    }
}
