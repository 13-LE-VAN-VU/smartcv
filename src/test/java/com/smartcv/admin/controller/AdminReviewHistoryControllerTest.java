package com.smartcv.admin.controller;

import com.smartcv.admin.service.AdminReviewHistoryService;
import com.smartcv.security.SecurityConfig;
import com.smartcv.persistence.repository.account.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminReviewHistoryController.class)
@Import(SecurityConfig.class)
class AdminReviewHistoryControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean UserRepository userRepository;
    @MockitoBean AdminReviewHistoryService service;

    @Test
    void adminShouldAccessReviewHistory() throws Exception {
        when(service.search(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/admin/review-history")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/review-history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userRoleShouldBeForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/review-history")
                        .with(user("user").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
