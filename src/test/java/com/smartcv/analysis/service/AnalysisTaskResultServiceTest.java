
package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisTaskResultServiceTest {

    @Mock
    private AnalysisTaskRepository analysisTaskRepository;

    @InjectMocks
    private AnalysisTaskResultService analysisTaskResultService;

    private final Long analysisId = 1L;

    private final AnalysisTaskType taskType =
            AnalysisTaskType.CV_STATISTICS;

    // =====================================================
    // GET STATUS
    // =====================================================

    @Test
    void getStatus_ShouldReturnCurrentStatus_WhenTaskExists() {

        AnalysisTask task = mock(AnalysisTask.class);

        when(analysisTaskRepository.findByAnalysis_IdAndTaskType(
                analysisId,
                taskType
        )).thenReturn(Optional.of(task));

        when(task.getStatus())
                .thenReturn(AnalysisTaskStatus.RUNNING);

        AnalysisTaskStatus result =
                analysisTaskResultService.getStatus(
                        analysisId,
                        taskType
                );

        assertEquals(AnalysisTaskStatus.RUNNING, result);

        verify(analysisTaskRepository)
                .findByAnalysis_IdAndTaskType(analysisId, taskType);
    }

    @Test
    void getStatus_ShouldThrowException_WhenTaskDoesNotExist() {

        when(analysisTaskRepository.findByAnalysis_IdAndTaskType(
                analysisId,
                taskType
        )).thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> analysisTaskResultService.getStatus(
                        analysisId,
                        taskType
                )
        );
    }

    @Test
    void getStatus_ShouldThrowException_WhenAnalysisIdIsInvalid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.getStatus(0L, taskType)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.getStatus(-1L, taskType)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.getStatus(null, taskType)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void getStatus_ShouldThrowException_WhenTaskTypeIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.getStatus(
                        analysisId,
                        null
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // =====================================================
    // COMPLETE
    // =====================================================

    @Test
    void complete_ShouldCompleteTask_WhenTaskIsRunning() {

        AnalysisTask task = findLockedTask(
                AnalysisTaskStatus.RUNNING
        );

        String message = "Task completed successfully";

        boolean result = analysisTaskResultService.complete(
                analysisId,
                taskType,
                message
        );

        assertTrue(result);

        verify(task).complete(message);
    }

    @Test
    void complete_ShouldReturnFalse_WhenTaskDoesNotExist() {

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )).thenReturn(Optional.empty());

        boolean result = analysisTaskResultService.complete(
                analysisId,
                taskType,
                "Completed"
        );

        assertFalse(result);
    }

    @Test
    void complete_ShouldReturnFalse_WhenTaskIsNotRunning() {

        verifyCannotComplete(AnalysisTaskStatus.PENDING);
        verifyCannotComplete(AnalysisTaskStatus.COMPLETED);
        verifyCannotComplete(AnalysisTaskStatus.FAILED);
        verifyCannotComplete(AnalysisTaskStatus.SKIPPED);
    }

    @Test
    void complete_ShouldThrowException_WhenInputIsInvalid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.complete(
                        null,
                        taskType,
                        "Completed"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.complete(
                        analysisId,
                        null,
                        "Completed"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // =====================================================
    // FAIL
    // =====================================================

    @Test
    void fail_ShouldFailTask_WhenTaskIsRunning() {

        AnalysisTask task = findLockedTask(
                AnalysisTaskStatus.RUNNING
        );

        String errorCode = "PDF_PROCESSING_FAILED";
        String message = "Cannot process PDF file";

        boolean result = analysisTaskResultService.fail(
                analysisId,
                taskType,
                errorCode,
                message
        );

        assertTrue(result);

        verify(task).fail(errorCode, message);
    }

    @Test
    void fail_ShouldReturnFalse_WhenTaskDoesNotExist() {

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )).thenReturn(Optional.empty());

        boolean result = analysisTaskResultService.fail(
                analysisId,
                taskType,
                "TASK_FAILED",
                "Task failed"
        );

        assertFalse(result);
    }

    @Test
    void fail_ShouldReturnFalse_WhenTaskIsNotRunning() {

        verifyCannotFail(AnalysisTaskStatus.PENDING);
        verifyCannotFail(AnalysisTaskStatus.COMPLETED);
        verifyCannotFail(AnalysisTaskStatus.FAILED);
        verifyCannotFail(AnalysisTaskStatus.SKIPPED);
    }

    @Test
    void fail_ShouldThrowException_WhenErrorCodeIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.fail(
                        analysisId,
                        taskType,
                        null,
                        "Task failed"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void fail_ShouldThrowException_WhenErrorCodeIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.fail(
                        analysisId,
                        taskType,
                        " ",
                        "Task failed"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void fail_ShouldThrowException_WhenErrorCodeExceeds100Characters() {

        String errorCode = "A".repeat(101);

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.fail(
                        analysisId,
                        taskType,
                        errorCode,
                        "Task failed"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void fail_ShouldThrowException_WhenInputIsInvalid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.fail(
                        0L,
                        taskType,
                        "TASK_FAILED",
                        "Task failed"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.fail(
                        analysisId,
                        null,
                        "TASK_FAILED",
                        "Task failed"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // =====================================================
    // SKIP
    // =====================================================

    @Test
    void skip_ShouldSkipTask_WhenTaskIsPending() {

        AnalysisTask task = findLockedTask(
                AnalysisTaskStatus.PENDING
        );

        String message = "Dependency task failed";

        boolean result = analysisTaskResultService.skip(
                analysisId,
                taskType,
                message
        );

        assertTrue(result);

        verify(task).skip(message);
    }

    @Test
    void skip_ShouldReturnFalse_WhenTaskDoesNotExist() {

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )).thenReturn(Optional.empty());

        boolean result = analysisTaskResultService.skip(
                analysisId,
                taskType,
                "Skipped"
        );

        assertFalse(result);
    }

    @Test
    void skip_ShouldReturnFalse_WhenTaskIsNotPending() {

        verifyCannotSkip(AnalysisTaskStatus.RUNNING);
        verifyCannotSkip(AnalysisTaskStatus.COMPLETED);
        verifyCannotSkip(AnalysisTaskStatus.FAILED);
        verifyCannotSkip(AnalysisTaskStatus.SKIPPED);
    }

    @Test
    void skip_ShouldThrowException_WhenMessageIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.skip(
                        analysisId,
                        taskType,
                        null
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void skip_ShouldThrowException_WhenMessageIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.skip(
                        analysisId,
                        taskType,
                        " "
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void skip_ShouldThrowException_WhenInputIsInvalid() {

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.skip(
                        -1L,
                        taskType,
                        "Skipped"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> analysisTaskResultService.skip(
                        analysisId,
                        null,
                        "Skipped"
                )
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // =====================================================
    // HELPER METHODS
    // =====================================================

    private AnalysisTask findLockedTask(
            AnalysisTaskStatus status
    ) {

        AnalysisTask task = mock(AnalysisTask.class);

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )).thenReturn(Optional.of(task));

        when(task.getStatus()).thenReturn(status);

        return task;
    }

    private void verifyCannotComplete(
            AnalysisTaskStatus status
    ) {

        AnalysisTask task = findLockedTask(status);

        boolean result = analysisTaskResultService.complete(
                analysisId,
                taskType,
                "Completed"
        );

        assertFalse(result);

        verify(task, never()).complete(anyString());
    }

    private void verifyCannotFail(
            AnalysisTaskStatus status
    ) {

        AnalysisTask task = findLockedTask(status);

        boolean result = analysisTaskResultService.fail(
                analysisId,
                taskType,
                "TASK_FAILED",
                "Task failed"
        );

        assertFalse(result);

        verify(task, never()).fail(
                anyString(),
                anyString()
        );
    }

    private void verifyCannotSkip(
            AnalysisTaskStatus status
    ) {

        AnalysisTask task = findLockedTask(status);

        boolean result = analysisTaskResultService.skip(
                analysisId,
                taskType,
                "Skipped"
        );

        assertFalse(result);

        verify(task, never()).skip(anyString());
    }
}
