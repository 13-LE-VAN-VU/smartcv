package com.smartcv.admin.controller;

import com.smartcv.admin.service.AdminSkillService;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminSkillController.class)
@Import(SecurityConfig.class)
class AdminSkillControllerSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AdminSkillService service;
    @MockitoBean UserRepository userRepository;

    @Test
    void anonymousCannotAccessSkills() throws Exception {
        mockMvc.perform(get("/api/admin/skills"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotAccessSkills() throws Exception {
        mockMvc.perform(get("/api/admin/skills")
                        .with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessSkills() throws Exception {
        when(service.search(any(), any(), any(), any())).thenReturn(Page.empty());
        mockMvc.perform(get("/api/admin/skills")
                        .with(user("administrator").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
