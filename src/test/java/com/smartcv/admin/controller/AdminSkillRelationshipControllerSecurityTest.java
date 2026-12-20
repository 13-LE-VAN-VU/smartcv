package com.smartcv.admin.controller;

import com.smartcv.admin.service.AdminSkillRelationshipService;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminSkillRelationshipController.class)
@Import(SecurityConfig.class)
class AdminSkillRelationshipControllerSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AdminSkillRelationshipService service;
    @MockitoBean UserRepository userRepository;

    @Test
    void anonymousCannotAccessSkillRelationships() throws Exception {
        mockMvc.perform(get("/api/admin/skill-relationships"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotAccessSkillRelationships() throws Exception {
        mockMvc.perform(get("/api/admin/skill-relationships")
                        .with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanListSkillRelationships() throws Exception {
        when(service.list()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/skill-relationships")
                        .with(user("administrator").roles("ADMIN")))
                .andExpect(status().isOk());
    }
}
