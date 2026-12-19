package com.smartcv.user.controller;

import com.smartcv.auth.dto.response.CurrentUserResponse;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.CustomUserDetails;
import com.smartcv.security.SecurityConfig;
import com.smartcv.user.dto.request.UpdateProfileRequest;
import com.smartcv.user.service.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private UsernamePasswordAuthenticationToken authentication;

    @BeforeEach
    void setUp() {
        User databaseUser = mock(User.class);
        when(databaseUser.getId()).thenReturn(25L);
        when(databaseUser.getRole()).thenReturn(UserRole.USER);
        when(databaseUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findById(25L)).thenReturn(Optional.of(databaseUser));

        CustomUserDetails principal = new CustomUserDetails(databaseUser);
        authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()
        );
    }

    @Test
    void getMeShouldIncludeFullNameAndSafeAccountFields() throws Exception {
        when(userService.getCurrentUser(25L)).thenReturn(
                new CurrentUserResponse(25L, "Nguyen Van A", "user01", "a@example.com", "USER")
        );

        mockMvc.perform(get("/api/users/me").with(authentication(authentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.fullName").value("Nguyen Van A"))
                .andExpect(jsonPath("$.username").value("user01"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void updateMeShouldAcceptFullNameAndIgnoreUnapprovedFields() throws Exception {
        when(userService.updateFullName(eq(25L), any(UpdateProfileRequest.class)))
                .thenAnswer(invocation -> {
                    UpdateProfileRequest request = invocation.getArgument(1);
                    return new CurrentUserResponse(
                            25L, request.fullName(), "user01", "a@example.com", "USER"
                    );
                });

        mockMvc.perform(put("/api/users/me")
                        .with(authentication(authentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                                {
                                  "fullName": "  Nguyen Van C  ",
                                  "username": "attacker",
                                  "email": "attacker@example.com",
                                  "role": "ADMIN",
                                  "userId": 999
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyen Van C"))
                .andExpect(jsonPath("$.username").value("user01"))
                .andExpect(jsonPath("$.email").value("a@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));

        verify(userService).updateFullName(eq(25L), argThat(request ->
                "Nguyen Van C".equals(request.fullName())
        ));
    }

    @Test
    void updateMeShouldRejectBlankFullName() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .with(authentication(authentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"fullName\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateFullName(anyLong(), any());
    }

    @Test
    void updateMeShouldRejectMissingFullName() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .with(authentication(authentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateFullName(anyLong(), any());
    }

    @Test
    void updateMeShouldRejectFullNameLongerThan100Characters() throws Exception {
        String tooLong = "x".repeat(101);
        mockMvc.perform(put("/api/users/me")
                        .with(authentication(authentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"fullName\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateFullName(anyLong(), any());
    }

    @Test
    void updateMeWithoutCsrfShouldBeForbidden() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .with(authentication(authentication))
                        .contentType("application/json")
                        .content("{\"fullName\":\"Nguyen Van D\"}"))
                .andExpect(status().isForbidden());

        verify(userService, never()).updateFullName(anyLong(), any());
    }

    @Test
    void updateMeWithoutAuthenticationShouldBeUnauthorized() throws Exception {
        mockMvc.perform(put("/api/users/me")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"fullName\":\"Nguyen Van E\"}"))
                .andExpect(status().isUnauthorized());

        verify(userService, never()).updateFullName(anyLong(), any());
    }
}
