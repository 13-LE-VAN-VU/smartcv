package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkillDiscoveryRun;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisDeletionServiceTest {

    private AnalysisRepository analysisRepository;
    private AnalysisSkillDiscoveryRunRepository discoveryRunRepository;
    private AnalysisDeletionService service;

    @BeforeEach
    void setUp() {
        analysisRepository = mock(AnalysisRepository.class);
        discoveryRunRepository = mock(AnalysisSkillDiscoveryRunRepository.class);
        service = new AnalysisDeletionService(
                analysisRepository,
                discoveryRunRepository
        );
    }

    @Test
    void shouldDeleteCompletedAnalysisOwnedByCurrentUser() {
        Analysis analysis = analysisOwnedBy(42L, AnalysisStatus.COMPLETED);
        when(analysisRepository.findByIdWithLock(15L))
                .thenReturn(Optional.of(analysis));
        when(discoveryRunRepository.findByAnalysisIdWithLock(15L))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.deleteAnalysis(15L, 42L));

        verify(analysisRepository).delete(analysis);
        verify(analysisRepository).flush();
    }

    @Test
    void shouldDeleteWhenDiscoveryRunHasNotStarted() {
        Analysis analysis = analysisOwnedBy(42L, AnalysisStatus.PARTIAL);
        AnalysisSkillDiscoveryRun run = mock(AnalysisSkillDiscoveryRun.class);
        when(run.getStatus()).thenReturn(SkillDiscoveryRunStatus.PENDING);
        when(run.getStartedAt()).thenReturn(null);

        when(analysisRepository.findByIdWithLock(15L))
                .thenReturn(Optional.of(analysis));
        when(discoveryRunRepository.findByAnalysisIdWithLock(15L))
                .thenReturn(Optional.of(run));

        assertDoesNotThrow(() -> service.deleteAnalysis(15L, 42L));

        verify(analysisRepository).delete(analysis);
        verify(analysisRepository).flush();
    }

    @Test
    void shouldRejectDeletionWhileSkillDiscoveryIsRunning() {
        Analysis analysis = analysisOwnedBy(42L, AnalysisStatus.COMPLETED);
        AnalysisSkillDiscoveryRun run = mock(AnalysisSkillDiscoveryRun.class);
        when(run.getStatus()).thenReturn(SkillDiscoveryRunStatus.PENDING);
        when(run.getStartedAt()).thenReturn(LocalDateTime.now());

        when(analysisRepository.findByIdWithLock(15L))
                .thenReturn(Optional.of(analysis));
        when(discoveryRunRepository.findByAnalysisIdWithLock(15L))
                .thenReturn(Optional.of(run));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAnalysis(15L, 42L)
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(analysisRepository, never()).delete(any());
        verify(analysisRepository, never()).flush();
    }

    @Test
    void shouldRejectPendingOrRunningAnalysis() {
        for (AnalysisStatus status : new AnalysisStatus[]{
                AnalysisStatus.PENDING,
                AnalysisStatus.RUNNING
        }) {
            reset(analysisRepository, discoveryRunRepository);
            Analysis analysis = analysisOwnedBy(42L, status);
            when(analysisRepository.findByIdWithLock(15L))
                    .thenReturn(Optional.of(analysis));

            ResponseStatusException exception = assertThrows(
                    ResponseStatusException.class,
                    () -> service.deleteAnalysis(15L, 42L)
            );

            assertEquals(409, exception.getStatusCode().value());
            verify(discoveryRunRepository, never())
                    .findByAnalysisIdWithLock(anyLong());
            verify(analysisRepository, never()).delete(any());
        }
    }

    @Test
    void shouldReturnNotFoundForAnalysisOwnedByAnotherUser() {
        Analysis analysis = analysisOwnedBy(99L, AnalysisStatus.COMPLETED);
        when(analysisRepository.findByIdWithLock(15L))
                .thenReturn(Optional.of(analysis));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAnalysis(15L, 42L)
        );

        assertEquals(404, exception.getStatusCode().value());
        verifyNoInteractions(discoveryRunRepository);
        verify(analysisRepository, never()).delete(any());
    }

    @Test
    void shouldReturnNotFoundWhenAnalysisDoesNotExist() {
        when(analysisRepository.findByIdWithLock(15L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAnalysis(15L, 42L)
        );

        assertEquals(404, exception.getStatusCode().value());
        verifyNoInteractions(discoveryRunRepository);
        verify(analysisRepository, never()).delete(any());
    }

    @Test
    void shouldRejectInvalidAnalysisIdAndUserId() {
        ResponseStatusException invalidId = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAnalysis(0L, 42L)
        );
        assertEquals(400, invalidId.getStatusCode().value());

        ResponseStatusException invalidUser = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteAnalysis(15L, null)
        );
        assertEquals(401, invalidUser.getStatusCode().value());

        verifyNoInteractions(analysisRepository, discoveryRunRepository);
    }

    private Analysis analysisOwnedBy(Long userId, AnalysisStatus status) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);

        Analysis analysis = mock(Analysis.class);
        when(analysis.getUser()).thenReturn(user);
        when(analysis.getStatus()).thenReturn(status);
        return analysis;
    }
}
