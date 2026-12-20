package com.smartcv.analysis.service;

import com.smartcv.analysis.pipeline.handler.AnalysisTaskHandler;
import com.smartcv.analysis.pipeline.handler.IncompleteScoreCalculationException;
import com.smartcv.analysis.pipeline.registry.AnalysisTaskHandlerRegistry;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisTaskExecutionServiceTest {

    private static final Long ANALYSIS_ID = 1L;

    private static final AnalysisTaskType TASK_TYPE =
            AnalysisTaskType.CV_STATISTICS;

    @Mock
    private TaskClaimService taskClaimService;

    @Mock
    private AnalysisTaskHandlerRegistry handlerRegistry;

    @Mock
    private AnalysisTaskResultService taskResultService;

    @Mock
    private AnalysisTaskHandler handler;

    @InjectMocks
    private AnalysisTaskExecutionService service;

    // =====================================================
    // 1. INPUT VALIDATION
    // =====================================================

    @Test
    void execute_shouldRejectNullAnalysisId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(null, TASK_TYPE)
        );

        verifyNoInteractions(
                handlerRegistry,
                taskClaimService,
                taskResultService,
                handler
        );
    }

    @Test
    void execute_shouldRejectZeroAnalysisId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(0L, TASK_TYPE)
        );

        verifyNoInteractions(
                handlerRegistry,
                taskClaimService,
                taskResultService,
                handler
        );
    }

    @Test
    void execute_shouldRejectNegativeAnalysisId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(-1L, TASK_TYPE)
        );

        verifyNoInteractions(
                handlerRegistry,
                taskClaimService,
                taskResultService,
                handler
        );
    }

    @Test
    void execute_shouldRejectNullTaskType() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.execute(ANALYSIS_ID, null)
        );

        verifyNoInteractions(
                handlerRegistry,
                taskClaimService,
                taskResultService,
                handler
        );
    }

    // =====================================================
    // 2. HANDLER REGISTRATION
    // =====================================================

    @Test
    void execute_shouldReturnSystemErrorWhenHandlerNotFound() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenThrow(new IllegalStateException("Handler not found"));

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals(ANALYSIS_ID, result.analysisId());
        assertEquals(TASK_TYPE, result.taskType());
        assertEquals("HANDLER_NOT_FOUND", result.errorCode());

        verify(handlerRegistry).getRequiredHandler(TASK_TYPE);

        verifyNoInteractions(taskClaimService, taskResultService, handler);
    }

    // =====================================================
    // 3. TASK CLAIM
    // =====================================================

    @Test
    void execute_shouldReturnNotClaimedWhenClaimFails() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(false);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.NOT_CLAIMED,
                result.outcome()
        );

        assertEquals(ANALYSIS_ID, result.analysisId());
        assertEquals(TASK_TYPE, result.taskType());
        assertNull(result.errorCode());

        verify(handlerRegistry).getRequiredHandler(TASK_TYPE);
        verify(taskClaimService).claim(ANALYSIS_ID, TASK_TYPE);

        verifyNoInteractions(taskResultService, handler);
    }

    @Test
    void execute_shouldReturnSystemErrorWhenClaimThrowsException() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenThrow(new RuntimeException("Database unavailable"));

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals("TASK_CLAIM_FAILED", result.errorCode());
        assertEquals("Database unavailable", result.message());

        verifyNoInteractions(taskResultService, handler);
    }

    // =====================================================
    // 4. HANDLER EXECUTION
    // =====================================================

    @Test
    void execute_shouldCompleteTaskWhenHandlerSucceeds() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        when(taskResultService.complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        )).thenReturn(true);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.COMPLETED,
                result.outcome()
        );

        assertEquals(ANALYSIS_ID, result.analysisId());
        assertEquals(TASK_TYPE, result.taskType());
        assertNull(result.errorCode());

        verify(handler).execute(ANALYSIS_ID);

        verify(taskResultService).complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        );

        verify(taskResultService, never()).fail(
                anyLong(),
                any(),
                anyString(),
                anyString()
        );
    }

    @Test
    void execute_shouldRecordFailureWhenHandlerThrowsException() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        doThrow(new RuntimeException("Handler execution error"))
                .when(handler)
                .execute(ANALYSIS_ID);

        when(taskResultService.fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "TASK_EXECUTION_FAILED",
                "Handler execution error"
        )).thenReturn(true);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.FAILED,
                result.outcome()
        );

        assertEquals("TASK_EXECUTION_FAILED", result.errorCode());
        assertEquals("Handler execution error", result.message());

        verify(taskResultService).fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "TASK_EXECUTION_FAILED",
                "Handler execution error"
        );

        verify(taskResultService, never()).complete(
                anyLong(),
                any(),
                anyString()
        );
    }

    @Test
    void execute_shouldRecordSpecificFailureCodeForIncompleteScoreCalculation() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);
        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        doThrow(new IncompleteScoreCalculationException(
                java.util.List.of("Related Skills", "ATS")
        )).when(handler).execute(ANALYSIS_ID);

        when(taskResultService.fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "SCORE_COMPONENTS_INCOMPLETE",
                "Không thể hoàn tất Match Score. Thiếu thành phần: Related Skills, ATS"
        )).thenReturn(true);

        AnalysisTaskExecutionResult result = service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(AnalysisTaskExecutionResult.Outcome.FAILED, result.outcome());
        assertEquals("SCORE_COMPONENTS_INCOMPLETE", result.errorCode());
        verify(taskResultService).fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "SCORE_COMPONENTS_INCOMPLETE",
                "Không thể hoàn tất Match Score. Thiếu thành phần: Related Skills, ATS"
        );
    }

    @Test
    void execute_shouldUseFallbackMessageWhenExceptionMessageIsNull() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        doThrow(new RuntimeException())
                .when(handler)
                .execute(ANALYSIS_ID);

        when(taskResultService.fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "TASK_EXECUTION_FAILED",
                "Task execution failed: RuntimeException"
        )).thenReturn(true);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.FAILED,
                result.outcome()
        );

        assertEquals(
                "Task execution failed: RuntimeException",
                result.message()
        );
    }

    // =====================================================
    // 5. COMPLETION PERSISTENCE
    // =====================================================

    @Test
    void execute_shouldReturnSystemErrorWhenCompletionReturnsFalse() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        when(taskResultService.complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        )).thenReturn(false);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals(
                "TASK_RESULT_PERSISTENCE_FAILED",
                result.errorCode()
        );

        verify(handler).execute(ANALYSIS_ID);
    }

    @Test
    void execute_shouldReturnSystemErrorWhenCompletionThrowsException() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        when(taskResultService.complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        )).thenThrow(new RuntimeException("Cannot update database"));

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals(
                "TASK_RESULT_PERSISTENCE_FAILED",
                result.errorCode()
        );

        assertEquals("Cannot update database", result.message());
    }

    // =====================================================
    // 6. FAILURE PERSISTENCE
    // =====================================================

    @Test
    void execute_shouldReturnSystemErrorWhenFailureRecordingReturnsFalse() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        doThrow(new RuntimeException("Handler error"))
                .when(handler)
                .execute(ANALYSIS_ID);

        when(taskResultService.fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "TASK_EXECUTION_FAILED",
                "Handler error"
        )).thenReturn(false);

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals(
                "TASK_RESULT_PERSISTENCE_FAILED",
                result.errorCode()
        );
    }

    @Test
    void execute_shouldReturnSystemErrorWhenFailureRecordingThrowsException() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);

        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);

        doThrow(new RuntimeException("Handler error"))
                .when(handler)
                .execute(ANALYSIS_ID);

        when(taskResultService.fail(
                ANALYSIS_ID,
                TASK_TYPE,
                "TASK_EXECUTION_FAILED",
                "Handler error"
        )).thenThrow(new RuntimeException("Failure persistence error"));

        AnalysisTaskExecutionResult result =
                service.execute(ANALYSIS_ID, TASK_TYPE);

        assertEquals(
                AnalysisTaskExecutionResult.Outcome.SYSTEM_ERROR,
                result.outcome()
        );

        assertEquals(
                "TASK_RESULT_PERSISTENCE_FAILED",
                result.errorCode()
        );

        assertEquals("Failure persistence error", result.message());
    }
    @Test
    void execute_shouldSetAndRestoreMdcAroundHandlerExecution() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);
        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);
        when(taskResultService.complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        )).thenReturn(true);

        MDC.put("analysisId", "outer-analysis");
        MDC.put("taskType", "outer-task");

        try {
            doAnswer(invocation -> {
                assertEquals("1", MDC.get("analysisId"));
                assertEquals("CV_STATISTICS", MDC.get("taskType"));
                return null;
            }).when(handler).execute(ANALYSIS_ID);

            AnalysisTaskExecutionResult result =
                    service.execute(ANALYSIS_ID, TASK_TYPE);

            assertEquals(
                    AnalysisTaskExecutionResult.Outcome.COMPLETED,
                    result.outcome()
            );
            assertEquals("outer-analysis", MDC.get("analysisId"));
            assertEquals("outer-task", MDC.get("taskType"));
        } finally {
            MDC.clear();
        }
    }

    @Test
    void execute_shouldClearMdcWhenNoPreviousContextExists() {
        when(handlerRegistry.getRequiredHandler(TASK_TYPE))
                .thenReturn(handler);
        when(taskClaimService.claim(ANALYSIS_ID, TASK_TYPE))
                .thenReturn(true);
        when(taskResultService.complete(
                ANALYSIS_ID,
                TASK_TYPE,
                "Task completed successfully"
        )).thenReturn(true);

        MDC.clear();

        try {
            service.execute(ANALYSIS_ID, TASK_TYPE);

            assertNull(MDC.get("analysisId"));
            assertNull(MDC.get("taskType"));
        } finally {
            MDC.clear();
        }
    }

}
