
package com.smartcv.admin.controller;

import com.smartcv.admin.dto.AdminDashboardSummaryResponse;
import com.smartcv.admin.service.AdminDashboardService;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.CustomUserDetails;
import com.smartcv.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminDashboardController.class)
@Import(SecurityConfig.class)
class AdminDashboardControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserRepository userRepository;

    @MockitoBean
    AdminDashboardService service;

    @Test
    void adminShouldAccessDashboardSummary() throws Exception {
        when(service.getSummary()).thenReturn(new AdminDashboardSummaryResponse(
                10, 7, 3, 8, 2, 5, 2, 1, 1, 1));

        mockMvc.perform(get("/api/admin/dashboard/summary")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSkills").value(10))
                .andExpect(jsonPath("$.pendingSuggestions").value(2));
    }

    @Test
    void userRoleShouldBeForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard/summary")
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleDowngradeMustTakeEffectOnTheNextAdminRequest() throws Exception {
        User currentUser = createUser(UserRole.USER, UserStatus.ACTIVE);
        when(userRepository.findById(7L)).thenReturn(Optional.of(currentUser));

        UserDetails adminPrincipal = new CustomUserDetails(
                createUser(UserRole.ADMIN, UserStatus.ACTIVE));

        mockMvc.perform(get("/api/admin/dashboard/summary")
                        .with(user(adminPrincipal)))
                .andExpect(status().isForbidden());
    }

    @Test
    void blockedAccountMustLoseItsSessionOnTheNextRequest() throws Exception {
        when(userRepository.findById(7L)).thenReturn(
                Optional.of(createUser(UserRole.ADMIN, UserStatus.BLOCKED)));

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(get("/api/admin/dashboard/summary")
                        .session(session)
                        .with(user(new CustomUserDetails(
                                createUser(UserRole.ADMIN, UserStatus.ACTIVE)))))
                .andExpect(status().isUnauthorized());

        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }

    private User createUser(UserRole role, UserStatus status) throws Exception {
        User user = new User(
                "Test",
                "testuser",
                "test@example.com",
                "hash",
                role
        );

        var idField = User.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(user, 7L);

        user.changeStatus(status);
        return user;
    }

    @Test
    void anonymousShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }
}
