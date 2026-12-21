package com.smartcv.admin.controller;

import com.smartcv.persistence.entity.scoring.ScoreConfig;
import com.smartcv.persistence.entity.scoring.ScoreConfigStatus;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.scoring.ScoreConfigRepository;
import com.smartcv.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminScoreConfigController.class)
@Import(SecurityConfig.class)
class AdminScoreConfigControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean UserRepository userRepository;
    @MockitoBean ScoreConfigRepository scoreConfigRepository;

    @Test
    void adminCanReadActiveScoreConfig() throws Exception {
        ScoreConfig config = new ScoreConfig(1,
                new BigDecimal("50.00"), new BigDecimal("20.00"),
                new BigDecimal("15.00"), new BigDecimal("15.00"));
        config.activate();
        when(scoreConfigRepository.findByStatus(ScoreConfigStatus.ACTIVE))
                .thenReturn(Optional.of(config));

        mockMvc.perform(get("/api/admin/score-config")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hardSkillWeight").value(50.0))
                .andExpect(jsonPath("$.relatedSkillWeight").value(20.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void regularUserCannotReadScoreConfig() throws Exception {
        mockMvc.perform(get("/api/admin/score-config")
                        .with(user("member").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void missingActiveConfigReturnsNotFound() throws Exception {
        when(scoreConfigRepository.findByStatus(ScoreConfigStatus.ACTIVE))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/admin/score-config")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }
}
