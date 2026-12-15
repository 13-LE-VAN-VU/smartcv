
package com.smartcv.analysis.startup;

import com.smartcv.analysis.pipeline.AnalysisAsyncDispatcher;
import com.smartcv.analysis.pipeline.AnalysisDispatchResult;
import com.smartcv.analysis.service.AnalysisRecoveryService;
import com.smartcv.analysis.service.AnalysisTaskIntegrityService;

import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;

import com.smartcv.skill.discovery.SkillDiscoveryAsyncDispatcher;
import com.smartcv.skill.discovery.SkillDiscoveryDispatchResult;
import com.smartcv.skill.discovery.SkillDiscoveryPersistenceService;
import com.smartcv.skill.discovery.SkillDiscoveryProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisStartupRunnerTest {

    @Mock
    private AnalysisRepository analysisRepository;

    @Mock
    private AnalysisRecoveryService recoveryService;

    @Mock
    private AnalysisTaskIntegrityService integrityService;

    @Mock
    private AnalysisAsyncDispatcher asyncDispatcher;

    @Mock
    private SkillDiscoveryProperties skillDiscoveryProperties;

    @Mock
    private SkillDiscoveryPersistenceService skillDiscoveryPersistenceService;

    @Mock
    private SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher;

    private AnalysisStartupRunner runner;

    @BeforeEach
    void setUp() {
        runner = new AnalysisStartupRunner(
                analysisRepository,
                recoveryService,
                integrityService,
                asyncDispatcher,
                skillDiscoveryProperties,
                skillDiscoveryPersistenceService,
                skillDiscoveryAsyncDispatcher
        );
    }

    private void runStartup() throws Exception {
        runner.run(new DefaultApplicationArguments());
    }

    // ---------------------------------------------------------
    // 1. RECOVERY RUNNING ANALYSES
    // ---------------------------------------------------------

    @Test
    void run_shouldEnableDispatcher_whenNoRunningAnalyses()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        runStartup();

        verify(asyncDispatcher).enableDispatching();

        verify(recoveryService, never())
                .recoverInterruptedAnalysis(anyLong());

        verify(skillDiscoveryAsyncDispatcher, never())
                .enableDispatching();
    }

    @Test
    void run_shouldRecoverRunningAnalysis()
            throws Exception {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(10L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(10L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(integrityService.validateTaskStructure(10L))
                .thenReturn(List.of());

        when(recoveryService.recoverInterruptedAnalysis(10L))
                .thenReturn(true);

        stubEmptyPendingAnalyses();

        runStartup();

        verify(integrityService).validateTaskStructure(10L);
        verify(recoveryService).recoverInterruptedAnalysis(10L);
        verify(asyncDispatcher).enableDispatching();
    }

    @Test
    void run_shouldSkipInvalidAnalysisAndContinue()
            throws Exception {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(11L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(11L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(integrityService.validateTaskStructure(11L))
                .thenReturn(List.of("Missing task types"));

        stubEmptyPendingAnalyses();

        assertDoesNotThrow(this::runStartup);

        verify(recoveryService, never())
                .recoverInterruptedAnalysis(11L);

        verify(asyncDispatcher).enableDispatching();
    }

    @Test
    void run_shouldContinueWhenRecoveryReturnsFalse()
            throws Exception {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(12L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(12L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(integrityService.validateTaskStructure(12L))
                .thenReturn(List.of());

        when(recoveryService.recoverInterruptedAnalysis(12L))
                .thenReturn(false);

        stubEmptyPendingAnalyses();

        assertDoesNotThrow(this::runStartup);

        verify(asyncDispatcher).enableDispatching();
    }

    @Test
    void run_shouldNotEnableDispatcherWhenRecoveryThrows()
            throws Exception {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(13L));

        when(integrityService.validateTaskStructure(13L))
                .thenReturn(List.of());

        when(recoveryService.recoverInterruptedAnalysis(13L))
                .thenThrow(new RuntimeException("Recovery error"));

        assertThrows(
                RuntimeException.class,
                this::runStartup
        );

        verify(asyncDispatcher, never()).enableDispatching();
    }

    // ---------------------------------------------------------
    // 2. PENDING ANALYSIS DISPATCH
    // ---------------------------------------------------------

    @Test
    void run_shouldDispatchPendingAnalyses()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(21L, 22L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(22L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(asyncDispatcher.dispatch(21L))
                .thenReturn(AnalysisDispatchResult.SUBMITTED);

        when(asyncDispatcher.dispatch(22L))
                .thenReturn(AnalysisDispatchResult.SUBMITTED);

        runStartup();

        verify(asyncDispatcher).enableDispatching();
        verify(asyncDispatcher).dispatch(21L);
        verify(asyncDispatcher).dispatch(22L);
    }

    @Test
    void run_shouldSkipInvalidPendingAnalysis()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(31L, 32L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(32L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(asyncDispatcher.dispatch(31L))
                .thenReturn(AnalysisDispatchResult.INVALID_TASK_STRUCTURE);

        when(asyncDispatcher.dispatch(32L))
                .thenReturn(AnalysisDispatchResult.SUBMITTED);

        assertDoesNotThrow(this::runStartup);

        verify(asyncDispatcher).dispatch(31L);
        verify(asyncDispatcher).dispatch(32L);
    }

    @Test
    void run_shouldWaitAndRetryWhenExecutorRejects()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(41L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(41L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(asyncDispatcher.dispatch(41L))
                .thenReturn(AnalysisDispatchResult.EXECUTOR_REJECTED)
                .thenReturn(AnalysisDispatchResult.SUBMITTED);

        when(asyncDispatcher.waitForExecutorCapacity())
                .thenReturn(true);

        runStartup();

        verify(asyncDispatcher, times(2)).dispatch(41L);
        verify(asyncDispatcher).waitForExecutorCapacity();
    }

    @Test
    void run_shouldAcceptAlreadyRegisteredAnalysis()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(51L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(51L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(asyncDispatcher.dispatch(51L))
                .thenReturn(AnalysisDispatchResult.ALREADY_REGISTERED);

        assertDoesNotThrow(this::runStartup);
    }

    @Test
    void run_shouldFailWhenExecutorIsUnavailable()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(61L));

        when(asyncDispatcher.dispatch(61L))
                .thenReturn(AnalysisDispatchResult.EXECUTOR_REJECTED);

        when(asyncDispatcher.waitForExecutorCapacity())
                .thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                this::runStartup
        );
    }

    @Test
    void run_shouldFailWhenSubmissionFails()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(71L));

        when(asyncDispatcher.dispatch(71L))
                .thenReturn(AnalysisDispatchResult.SUBMISSION_FAILED);

        assertThrows(
                IllegalStateException.class,
                this::runStartup
        );
    }

    // ---------------------------------------------------------
    // 3. ANALYSIS KEYSET PAGINATION
    // ---------------------------------------------------------

    @Test
    void run_shouldContinueUsingLastIdOfPreviousBatch()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(0L),
                any(Pageable.class)
        )).thenReturn(List.of(100L, 101L, 102L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(102L),
                any(Pageable.class)
        )).thenReturn(List.of(150L));

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(150L),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(asyncDispatcher.dispatch(anyLong()))
                .thenReturn(AnalysisDispatchResult.SUBMITTED);

        runStartup();

        verify(asyncDispatcher).dispatch(100L);
        verify(asyncDispatcher).dispatch(101L);
        verify(asyncDispatcher).dispatch(102L);
        verify(asyncDispatcher).dispatch(150L);

        verify(analysisRepository).findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                eq(102L),
                any(Pageable.class)
        );
    }

    // ---------------------------------------------------------
    // 4. SKILL DISCOVERY FEATURE CONFIGURATION
    // ---------------------------------------------------------

    @Test
    void run_shouldSkipSkillDiscovery_whenFeatureDisabled()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        when(skillDiscoveryProperties.isEnabled())
                .thenReturn(false);

        runStartup();

        verify(skillDiscoveryAsyncDispatcher, never())
                .enableDispatching();

        verify(skillDiscoveryPersistenceService, never())
                .recoverRun(anyLong());

        verify(analysisRepository, never())
                .findNextIdsForSkillDiscovery(
                        anyLong(),
                        anyLong(),
                        anyList(),
                        any(Pageable.class)
                );
    }

    @Test
    void run_shouldFailWhenSkillDiscoveryCutoffIsInvalid()
            throws Exception {

        stubEmptyRunningAnalyses();

        when(skillDiscoveryProperties.isEnabled())
                .thenReturn(true);

        when(skillDiscoveryProperties.getMinAnalysisId())
                .thenReturn(0L);

        assertThrows(
                IllegalStateException.class,
                this::runStartup
        );

        verify(skillDiscoveryAsyncDispatcher, never())
                .enableDispatching();

        verify(asyncDispatcher, never())
                .enableDispatching();
    }

    // ---------------------------------------------------------
    // 5. SKILL DISCOVERY RECOVERY
    // ---------------------------------------------------------

    @Test
    void run_shouldRecoverAndDispatchEligibleSkillDiscovery()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                eq(List.of(
                        AnalysisStatus.COMPLETED,
                        AnalysisStatus.PARTIAL
                )),
                any(Pageable.class)
        )).thenReturn(List.of(100L, 105L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(105L),
                eq(List.of(
                        AnalysisStatus.COMPLETED,
                        AnalysisStatus.PARTIAL
                )),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(100L))
                .thenReturn(true);

        when(skillDiscoveryPersistenceService.recoverRun(105L))
                .thenReturn(true);

        when(skillDiscoveryAsyncDispatcher.dispatch(100L))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        when(skillDiscoveryAsyncDispatcher.dispatch(105L))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        runStartup();

        verify(skillDiscoveryAsyncDispatcher).enableDispatching();

        verify(skillDiscoveryPersistenceService).recoverRun(100L);
        verify(skillDiscoveryPersistenceService).recoverRun(105L);

        verify(skillDiscoveryAsyncDispatcher).dispatch(100L);
        verify(skillDiscoveryAsyncDispatcher).dispatch(105L);

        verify(analysisRepository).findNextIdsForSkillDiscovery(
                eq(100L),
                eq(105L),
                anyList(),
                any(Pageable.class)
        );
    }

    @Test
    void run_shouldNotDispatchWhenDiscoveryRunDoesNotNeedRecovery()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(110L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(110L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(110L))
                .thenReturn(false);

        runStartup();

        verify(skillDiscoveryPersistenceService).recoverRun(110L);

        verify(skillDiscoveryAsyncDispatcher, never())
                .dispatch(110L);
    }

    @Test
    void run_shouldContinueWhenOneDiscoveryRecoveryFails()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(110L, 120L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(120L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(110L))
                .thenThrow(new RuntimeException("Recovery error"));

        when(skillDiscoveryPersistenceService.recoverRun(120L))
                .thenReturn(true);

        when(skillDiscoveryAsyncDispatcher.dispatch(120L))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        assertDoesNotThrow(this::runStartup);

        verify(skillDiscoveryAsyncDispatcher, never())
                .dispatch(110L);

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(120L);

        verify(asyncDispatcher).enableDispatching();
    }

    // ---------------------------------------------------------
    // 6. SKILL DISCOVERY EXECUTOR RETRY
    // ---------------------------------------------------------

    @Test
    void run_shouldWaitAndRetrySkillDiscoveryWhenExecutorRejects()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(110L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(110L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(110L))
                .thenReturn(true);

        when(skillDiscoveryAsyncDispatcher.dispatch(110L))
                .thenReturn(SkillDiscoveryDispatchResult.EXECUTOR_REJECTED)
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        when(skillDiscoveryAsyncDispatcher.waitForExecutorCapacity())
                .thenReturn(true);

        runStartup();

        verify(skillDiscoveryAsyncDispatcher, times(2))
                .dispatch(110L);

        verify(skillDiscoveryAsyncDispatcher)
                .waitForExecutorCapacity();
    }

    @Test
    void run_shouldContinueWhenDiscoveryExecutorIsUnavailable()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(110L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(110L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(110L))
                .thenReturn(true);

        when(skillDiscoveryAsyncDispatcher.dispatch(110L))
                .thenReturn(SkillDiscoveryDispatchResult.EXECUTOR_REJECTED);

        when(skillDiscoveryAsyncDispatcher.waitForExecutorCapacity())
                .thenReturn(false);

        assertDoesNotThrow(this::runStartup);

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(110L);

        verify(asyncDispatcher).enableDispatching();
    }

    // ---------------------------------------------------------
    // 7. SKILL DISCOVERY KEYSET PAGINATION
    // ---------------------------------------------------------

    @Test
    void run_shouldUseLastDiscoveryIdForNextBatch()
            throws Exception {

        stubEmptyRunningAnalyses();
        stubEmptyPendingAnalyses();

        enableSkillDiscovery(100L);

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(99L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(110L, 120L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(120L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of(150L));

        when(analysisRepository.findNextIdsForSkillDiscovery(
                eq(100L),
                eq(150L),
                anyList(),
                any(Pageable.class)
        )).thenReturn(List.of());

        when(skillDiscoveryPersistenceService.recoverRun(anyLong()))
                .thenReturn(false);

        runStartup();

        verify(skillDiscoveryPersistenceService).recoverRun(110L);
        verify(skillDiscoveryPersistenceService).recoverRun(120L);
        verify(skillDiscoveryPersistenceService).recoverRun(150L);

        verify(analysisRepository).findNextIdsForSkillDiscovery(
                eq(100L),
                eq(120L),
                anyList(),
                any(Pageable.class)
        );

        verify(analysisRepository).findNextIdsForSkillDiscovery(
                eq(100L),
                eq(150L),
                anyList(),
                any(Pageable.class)
        );
    }

    // ---------------------------------------------------------
    // 8. TEST HELPERS
    // ---------------------------------------------------------

    private void enableSkillDiscovery(long minAnalysisId) {

        when(skillDiscoveryProperties.isEnabled())
                .thenReturn(true);

        when(skillDiscoveryProperties.getMinAnalysisId())
                .thenReturn(minAnalysisId);
    }

    private void stubEmptyRunningAnalyses() {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.RUNNING),
                anyLong(),
                any(Pageable.class)
        )).thenReturn(List.of());
    }

    private void stubEmptyPendingAnalyses() {

        when(analysisRepository.findNextIdsByStatus(
                eq(AnalysisStatus.PENDING),
                anyLong(),
                any(Pageable.class)
        )).thenReturn(List.of());
    }
}
