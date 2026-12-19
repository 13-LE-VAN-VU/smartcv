package com.smartcv.admin.controller;

import com.smartcv.admin.dto.AdminUserResponse;
import com.smartcv.admin.service.AdminUserService;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.CustomUserDetails;
import com.smartcv.security.SecurityConfig;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminUserController.class)
@Import(SecurityConfig.class)
class AdminUserControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private AdminUserService adminUserService;
    @MockitoBean private UserRepository userRepository;

    private UsernamePasswordAuthenticationToken adminAuthentication;
    private UsernamePasswordAuthenticationToken userAuthentication;

    @BeforeEach
    void setUp() {
        User admin = mock(User.class);
        when(admin.getId()).thenReturn(7L);
        when(admin.getRole()).thenReturn(UserRole.ADMIN);
        when(admin.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findById(7L)).thenReturn(Optional.of(admin));

        CustomUserDetails adminPrincipal = new CustomUserDetails(admin);
        adminAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                adminPrincipal, null, adminPrincipal.getAuthorities()
        );

        User user = mock(User.class);
        when(user.getId()).thenReturn(25L);
        when(user.getRole()).thenReturn(UserRole.USER);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findById(25L)).thenReturn(Optional.of(user));

        CustomUserDetails userPrincipal = new CustomUserDetails(user);
        userAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                userPrincipal, null, userPrincipal.getAuthorities()
        );
    }

    @Test
    void shouldReturnPaginatedUserListWithoutSensitiveFields() throws Exception {
        AdminUserResponse item = new AdminUserResponse(
                25L, "Nguyen Van A", "user01", "a@example.com",
                UserRole.USER, UserStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 2, 10, 0)
        );
        when(adminUserService.searchUsers(
                eq("nguyen"), eq(UserStatus.ACTIVE), any()
        )).thenReturn(new PageImpl<>(
                List.of(item),
                PageRequest.of(0, 20, Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )),
                1
        ));

        mockMvc.perform(get("/api/admin/users")
                        .param("q", "nguyen")
                        .param("status", "ACTIVE")
                        .with(authentication(adminAuthentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(25))
                .andExpect(jsonPath("$.content[0].username").value("user01"))
                .andExpect(jsonPath("$.content[0].role").value("USER"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());

        verify(adminUserService).searchUsers(eq("nguyen"), eq(UserStatus.ACTIVE), any());
    }

    @Test
    void shouldUseAuthenticatedAdminIdForStatusChange() throws Exception {
        AdminUserResponse response = new AdminUserResponse(
                25L, "Nguyen Van A", "user01", "a@example.com",
                UserRole.USER, UserStatus.BLOCKED, null, null
        );
        when(adminUserService.changeUserStatus(7L, 25L, UserStatus.BLOCKED))
                .thenReturn(response);

        mockMvc.perform(patch("/api/admin/users/25/status")
                        .param("adminId", "999")
                        .with(authentication(adminAuthentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"BLOCKED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        verify(adminUserService).changeUserStatus(7L, 25L, UserStatus.BLOCKED);
        verify(adminUserService, never()).changeUserStatus(999L, 25L, UserStatus.BLOCKED);
    }

    @Test
    void shouldRejectInvalidPageSize() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .param("size", "101")
                        .with(authentication(adminAuthentication)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void shouldRequireAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .with(authentication(userAuthentication)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void shouldRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void shouldRequireCsrfForStatusChange() throws Exception {
        mockMvc.perform(patch("/api/admin/users/25/status")
                        .with(authentication(adminAuthentication))
                        .contentType("application/json")
                        .content("{\"status\":\"BLOCKED\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void shouldRejectMissingStatus() throws Exception {
        mockMvc.perform(patch("/api/admin/users/25/status")
                        .with(authentication(adminAuthentication))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminUserService);
    }
}
