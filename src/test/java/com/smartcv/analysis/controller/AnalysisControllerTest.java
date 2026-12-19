package com.smartcv.analysis.controller;

import com.smartcv.analysis.dto.AnalysisHistoryResponse;
import com.smartcv.analysis.service.AnalysisDeletionService;
import com.smartcv.analysis.service.AnalysisDetailService;
import com.smartcv.analysis.service.AnalysisHistoryService;
import com.smartcv.analysis.service.AnalysisService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalysisController.class)
@Import(SecurityConfig.class)
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisService analysisService;

    @MockitoBean
    private AnalysisDetailService analysisDetailService;

    @MockitoBean
    private AnalysisHistoryService analysisHistoryService;

    @MockitoBean
    private AnalysisDeletionService analysisDeletionService;

    @MockitoBean
    private UserRepository userRepository;

    private UsernamePasswordAuthenticationToken userAuthentication;

    @BeforeEach
    void setUp() {
        User databaseUser = mock(User.class);
        when(databaseUser.getId()).thenReturn(25L);
        when(databaseUser.getRole()).thenReturn(UserRole.USER);
        when(databaseUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(userRepository.findById(25L)).thenReturn(Optional.of(databaseUser));

        CustomUserDetails principal = new CustomUserDetails(databaseUser);
        userAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities()
        );
    }

    @Test
    void shouldReturnHistoryForAuthenticatedPrincipalOnly() throws Exception {
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 19, 10, 0);
        AnalysisHistoryResponse response = new AnalysisHistoryResponse(
                List.of(new AnalysisHistoryResponse.AnalysisHistoryItem(
                        15L,
                        "COMPLETED",
                        new BigDecimal("82.50"),
                        createdAt,
                        createdAt.plusMinutes(2),
                        "backend.pdf",
                        "Java Backend Developer"
                )),
                0,
                10,
                1,
                1,
                true,
                true
        );

        when(analysisHistoryService.getHistory(25L, 0, 10))
                .thenReturn(response);

        mockMvc.perform(get("/api/analyses")
                        .param("page", "0")
                        .param("size", "10")
                        .param("userId", "999")
                        .with(authentication(userAuthentication)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].analysisId").value(15))
                .andExpect(jsonPath("$.items[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$.items[0].totalScore").value(82.50))
                .andExpect(jsonPath("$.items[0].jobTitle").value("Java Backend Developer"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.page").value(0));

        verify(analysisHistoryService).getHistory(25L, 0, 10);
        verify(analysisHistoryService, never()).getHistory(999L, 0, 10);
    }

    @Test
    void shouldRequireAuthenticationForHistory() throws Exception {
        mockMvc.perform(get("/api/analyses"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(analysisHistoryService);
    }

    @Test
    void shouldDeleteAnalysisForAuthenticatedPrincipalOnly() throws Exception {
        mockMvc.perform(delete("/api/analyses/15")
                        .param("userId", "999")
                        .with(authentication(userAuthentication))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(analysisDeletionService).deleteAnalysis(15L, 25L);
        verify(analysisDeletionService, never()).deleteAnalysis(15L, 999L);
    }

    @Test
    void shouldRequireAuthenticationForDeletion() throws Exception {
        mockMvc.perform(delete("/api/analyses/15").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(analysisDeletionService);
    }
}
