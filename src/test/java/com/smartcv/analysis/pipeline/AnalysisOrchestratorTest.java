package com.smartcv.analysis.pipeline;

import com.smartcv.analysis.service.AnalysisFinalizationService;
import com.smartcv.analysis.service.AnalysisTaskExecutionService;
import com.smartcv.analysis.service.AnalysisTaskExecutionResult;
import com.smartcv.analysis.service.AnalysisTaskResultService;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.skill.discovery.SkillDiscoveryAsyncDispatcher;
import com.smartcv.skill.discovery.SkillDiscoveryDispatchResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisOrchestratorTest {

    private static final Long ANALYSIS_ID = 10L;

    private AnalysisTaskExecutionService taskExecutionService;
    private AnalysisTaskResultService taskResultService;
    private AnalysisFinalizationService finalizationService;
    private SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher;

    private AnalysisOrchestrator orchestrator;

    @BeforeEach
    void setUp() {

        taskExecutionService = mock(AnalysisTaskExecutionService.class);
        taskResultService = mock(AnalysisTaskResultService.class);
        finalizationService = mock(AnalysisFinalizationService.class);

        skillDiscoveryAsyncDispatcher =
                mock(SkillDiscoveryAsyncDispatcher.class);

        orchestrator = new AnalysisOrchestrator(
                taskExecutionService,
                taskResultService,
                finalizationService,
                skillDiscoveryAsyncDispatcher
        );

        // Mặc định cả 7 Task đều đã hoàn thành.
        mockAllTasksCompleted();
    }

    /**
     * COMPLETED:
     * Analysis hoàn thành đầy đủ.
     * Skill Discovery phải được dispatch.
     */
    @Test
    void shouldDispatchSkillDiscoveryWhenAnalysisIsCompleted() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.COMPLETED);

        when(skillDiscoveryAsyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(finalizationService).finalizeAnalysis(ANALYSIS_ID);

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);
    }

    /**
     * PARTIAL:
     * Analysis có kết quả một phần.
     * Skill Discovery vẫn phải được dispatch.
     */
    @Test
    void shouldDispatchSkillDiscoveryWhenAnalysisIsPartial() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.PARTIAL);

        when(skillDiscoveryAsyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);
    }

    /**
     * FAILED:
     * Analysis thất bại.
     * Không được kích hoạt Skill Discovery.
     */
    @Test
    void shouldNotDispatchSkillDiscoveryWhenAnalysisIsFailed() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.FAILED);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(finalizationService).finalizeAnalysis(ANALYSIS_ID);

        verify(skillDiscoveryAsyncDispatcher, never())
                .dispatch(anyLong());
    }

    /**
     * Dispatcher trả về DISABLED:
     * Skill Discovery đang bị tắt.
     * Không được ảnh hưởng đến Analysis.
     */
    @Test
    void shouldContinueNormallyWhenSkillDiscoveryIsDisabled() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.COMPLETED);

        when(skillDiscoveryAsyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(SkillDiscoveryDispatchResult.DISABLED);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);
    }

    /**
     * Dispatcher trả về SUBMITTED:
     * Yêu cầu Skill Discovery đã được gửi thành công.
     */
    @Test
    void shouldContinueNormallyWhenSkillDiscoveryIsSubmitted() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.COMPLETED);

        when(skillDiscoveryAsyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(SkillDiscoveryDispatchResult.SUBMITTED);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);
    }

    /**
     * Dispatcher ném RuntimeException:
     * Không được làm thất bại Analysis đã Finalize.
     */
    @Test
    void shouldNotFailAnalysisWhenSkillDiscoveryDispatchThrowsException() {

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.COMPLETED);

        doThrow(new IllegalStateException("Dispatcher error"))
                .when(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(finalizationService).finalizeAnalysis(ANALYSIS_ID);

        verify(skillDiscoveryAsyncDispatcher)
                .dispatch(ANALYSIS_ID);
    }

    /**
     * Semantic/Context là bước AI bổ sung. Khi một hoặc cả hai lỗi,
     * Java Skill Matching và ATS vẫn phải cho phép tính điểm cơ bản.
     */
    @Test
    void shouldCalculateBaselineScoreWhenAiEnrichmentTasksFail() {
        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.SEMANTIC_MATCHING
        )).thenReturn(AnalysisTaskStatus.FAILED);

        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.CONTEXT_CLASSIFICATION
        )).thenReturn(AnalysisTaskStatus.FAILED);

        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.SCORE_CALCULATION
        )).thenReturn(
                AnalysisTaskStatus.PENDING,
                AnalysisTaskStatus.COMPLETED
        );

        when(taskExecutionService.execute(
                ANALYSIS_ID,
                AnalysisTaskType.SCORE_CALCULATION
        )).thenReturn(AnalysisTaskExecutionResult.completed(
                ANALYSIS_ID,
                AnalysisTaskType.SCORE_CALCULATION,
                "Baseline score calculated"
        ));

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.PARTIAL);

        assertDoesNotThrow(() -> orchestrator.execute(ANALYSIS_ID));

        verify(taskExecutionService).execute(
                ANALYSIS_ID,
                AnalysisTaskType.SCORE_CALCULATION
        );
        verify(finalizationService).finalizeAnalysis(ANALYSIS_ID);
    }

    @Test
    void shouldRunContextClassificationWhenSemanticMatchingFails() {
        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.SEMANTIC_MATCHING
        )).thenReturn(AnalysisTaskStatus.FAILED);

        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.CONTEXT_CLASSIFICATION
        )).thenReturn(
                AnalysisTaskStatus.PENDING,
                AnalysisTaskStatus.COMPLETED
        );

        when(taskExecutionService.execute(
                ANALYSIS_ID,
                AnalysisTaskType.CONTEXT_CLASSIFICATION
        )).thenReturn(AnalysisTaskExecutionResult.completed(
                ANALYSIS_ID,
                AnalysisTaskType.CONTEXT_CLASSIFICATION,
                "Direct skill contexts classified"
        ));

        when(finalizationService.finalizeAnalysis(ANALYSIS_ID))
                .thenReturn(AnalysisStatus.PARTIAL);

        assertDoesNotThrow(() -> orchestrator.execute(ANALYSIS_ID));

        verify(taskExecutionService).execute(
                ANALYSIS_ID,
                AnalysisTaskType.CONTEXT_CLASSIFICATION
        );
        verify(finalizationService).finalizeAnalysis(ANALYSIS_ID);
    }

    /**
     * Task đầu tiên đang RUNNING:
     * Pipeline phải dừng.
     * Không được Finalize hoặc dispatch Skill Discovery.
     */
    @Test
    void shouldStopPipelineWhenTaskIsRunning() {

        when(taskResultService.getStatus(
                ANALYSIS_ID,
                AnalysisTaskType.CV_STATISTICS
        )).thenReturn(AnalysisTaskStatus.RUNNING);

        assertDoesNotThrow(
                () -> orchestrator.execute(ANALYSIS_ID)
        );

        verify(taskExecutionService, never())
                .execute(anyLong(), any());

        verify(finalizationService, never())
                .finalizeAnalysis(anyLong());

        verify(skillDiscoveryAsyncDispatcher, never())
                .dispatch(anyLong());
    }

    /**
     * Tạo trạng thái COMPLETED cho cả 7 Analysis Tasks.
     *
     * Giúp kiểm thử tập trung vào logic điều phối
     * và tích hợp Skill Discovery.
     */
    private void mockAllTasksCompleted() {

        AnalysisTaskType[] taskTypes = {
                AnalysisTaskType.CV_STATISTICS,
                AnalysisTaskType.SKILL_MATCHING,
                AnalysisTaskType.ATS_EVALUATION,
                AnalysisTaskType.SEMANTIC_MATCHING,
                AnalysisTaskType.CONTEXT_CLASSIFICATION,
                AnalysisTaskType.SCORE_CALCULATION,
                AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
        };

        for (AnalysisTaskType taskType : taskTypes) {

            when(taskResultService.getStatus(
                    ANALYSIS_ID,
                    taskType
            )).thenReturn(AnalysisTaskStatus.COMPLETED);
        }
    }
}