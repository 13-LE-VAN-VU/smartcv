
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
class TaskClaimServiceTest {

    @Mock
    private AnalysisTaskRepository analysisTaskRepository;

    @InjectMocks
    private TaskClaimService taskClaimService;

    private final Long analysisId = 1L;

    private final AnalysisTaskType taskType =
            AnalysisTaskType.CV_STATISTICS;

    // 1. Analysis ID null
    @Test
    void claim_ShouldThrowException_WhenAnalysisIdIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskClaimService.claim(null, taskType)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // 2. Analysis ID không hợp lệ
    @Test
    void claim_ShouldThrowException_WhenAnalysisIdIsZeroOrNegative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskClaimService.claim(0L, taskType)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> taskClaimService.claim(-1L, taskType)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // 3. Task type null
    @Test
    void claim_ShouldThrowException_WhenTaskTypeIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> taskClaimService.claim(analysisId, null)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // 4. Không tìm thấy Task
    @Test
    void claim_ShouldReturnFalse_WhenTaskDoesNotExist() {

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                ))
                .thenReturn(Optional.empty());

        boolean result = taskClaimService.claim(
                analysisId,
                taskType
        );

        assertFalse(result);

        verify(analysisTaskRepository)
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                );
    }

    // 5. Task PENDING: nhận quyền xử lý thành công
    @Test
    void claim_ShouldStartTaskAndReturnTrue_WhenTaskIsPending() {

        AnalysisTask task = mock(AnalysisTask.class);

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                ))
                .thenReturn(Optional.of(task));

        when(task.getStatus())
                .thenReturn(AnalysisTaskStatus.PENDING);

        boolean result = taskClaimService.claim(
                analysisId,
                taskType
        );

        assertTrue(result);

        verify(task).start();

        verify(analysisTaskRepository)
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                );
    }

    // 6. Task RUNNING: không được nhận lại
    @Test
    void claim_ShouldReturnFalse_WhenTaskIsRunning() {

        verifyTaskCannotBeClaimed(
                AnalysisTaskStatus.RUNNING
        );
    }

    // 7. Task COMPLETED: không được nhận lại
    @Test
    void claim_ShouldReturnFalse_WhenTaskIsCompleted() {

        verifyTaskCannotBeClaimed(
                AnalysisTaskStatus.COMPLETED
        );
    }

    // 8. Task FAILED: không được nhận lại
    @Test
    void claim_ShouldReturnFalse_WhenTaskIsFailed() {

        verifyTaskCannotBeClaimed(
                AnalysisTaskStatus.FAILED
        );
    }

    // 9. Task SKIPPED: không được nhận lại
    @Test
    void claim_ShouldReturnFalse_WhenTaskIsSkipped() {

        verifyTaskCannotBeClaimed(
                AnalysisTaskStatus.SKIPPED
        );
    }

    // Hàm hỗ trợ kiểm tra các trạng thái không được claim
    private void verifyTaskCannotBeClaimed(
            AnalysisTaskStatus status
    ) {

        AnalysisTask task = mock(AnalysisTask.class);

        when(analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                ))
                .thenReturn(Optional.of(task));

        when(task.getStatus()).thenReturn(status);

        boolean result = taskClaimService.claim(
                analysisId,
                taskType
        );

        assertFalse(result);

        verify(task, never()).start();
    }
}
