
package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisRecoveryServiceTest {

    private AnalysisRepository analysisRepository;
    private AnalysisTaskRepository analysisTaskRepository;
    private AnalysisTaskIntegrityService integrityService;

    private AnalysisRecoveryService recoveryService;

    @BeforeEach
    void setUp() {
        analysisRepository = mock(AnalysisRepository.class);
        analysisTaskRepository = mock(AnalysisTaskRepository.class);
        integrityService = mock(AnalysisTaskIntegrityService.class);

        recoveryService = new AnalysisRecoveryService(
                analysisRepository,
                analysisTaskRepository,
                integrityService
        );
    }

    /**
     * Tạo Analysis giả lập với trạng thái được chỉ định.
     */
    private Analysis createAnalysis(AnalysisStatus status) {
        Analysis analysis = mock(Analysis.class);

        when(analysis.getStatus()).thenReturn(status);

        return analysis;
    }

    /**
     * Tạo Task giả lập với trạng thái RUNNING.
     */
    private AnalysisTask createRunningTask() {
        AnalysisTask task = mock(AnalysisTask.class);

        return task;
    }

    /**
     * Thiết lập Repository trả về Analysis.
     */
    private void stubAnalysis(Long analysisId, Analysis analysis) {
        when(analysisRepository.findByIdWithLock(analysisId))
                .thenReturn(Optional.of(analysis));
    }

    // =====================================================
    // 1. KIỂM TRA INPUT
    // =====================================================

    @Test
    void recoverInterruptedAnalysis_shouldThrowException_whenAnalysisIdIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> recoveryService.recoverInterruptedAnalysis(null)
        );

        verifyNoInteractions(
                analysisRepository,
                analysisTaskRepository,
                integrityService
        );
    }

    @Test
    void recoverInterruptedAnalysis_shouldThrowException_whenAnalysisIdIsZero() {

        assertThrows(
                IllegalArgumentException.class,
                () -> recoveryService.recoverInterruptedAnalysis(0L)
        );

        verifyNoInteractions(
                analysisRepository,
                analysisTaskRepository,
                integrityService
        );
    }

    @Test
    void recoverInterruptedAnalysis_shouldThrowException_whenAnalysisIdIsNegative() {

        assertThrows(
                IllegalArgumentException.class,
                () -> recoveryService.recoverInterruptedAnalysis(-1L)
        );

        verifyNoInteractions(
                analysisRepository,
                analysisTaskRepository,
                integrityService
        );
    }

    // =====================================================
    // 2. KIỂM TRA ANALYSIS
    // =====================================================

    @Test
    void recoverInterruptedAnalysis_shouldReturnFalse_whenAnalysisDoesNotExist() {

        // Arrange
        Long analysisId = 1L;

        when(analysisRepository.findByIdWithLock(analysisId))
                .thenReturn(Optional.empty());

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertFalse(result);

        verify(analysisRepository).findByIdWithLock(analysisId);

        verifyNoInteractions(
                analysisTaskRepository,
                integrityService
        );
    }

    @Test
    void recoverInterruptedAnalysis_shouldReturnFalse_whenAnalysisIsPending() {

        // Arrange
        Long analysisId = 2L;

        Analysis analysis = createAnalysis(AnalysisStatus.PENDING);

        stubAnalysis(analysisId, analysis);

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertFalse(result);

        verifyNoInteractions(
                integrityService,
                analysisTaskRepository
        );

        verify(analysis, never()).recoverToPending();
    }

    @Test
    void recoverInterruptedAnalysis_shouldReturnFalse_whenAnalysisIsCompleted() {

        // Arrange
        Long analysisId = 3L;

        Analysis analysis = createAnalysis(AnalysisStatus.COMPLETED);

        stubAnalysis(analysisId, analysis);

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertFalse(result);

        verifyNoInteractions(
                integrityService,
                analysisTaskRepository
        );

        verify(analysis, never()).recoverToPending();
    }

    // =====================================================
    // 3. KIỂM TRA TÍNH TOÀN VẸN TASK
    // =====================================================

    @Test
    void recoverInterruptedAnalysis_shouldReturnFalse_whenTaskStructureIsInvalid() {

        // Arrange
        Long analysisId = 4L;

        Analysis analysis = createAnalysis(AnalysisStatus.RUNNING);

        stubAnalysis(analysisId, analysis);

        when(integrityService.validateTaskStructure(analysisId))
                .thenReturn(List.of("Missing task types"));

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertFalse(result);

        verify(integrityService)
                .validateTaskStructure(analysisId);

        // Không được truy vấn hoặc thay đổi Task.
        verifyNoInteractions(analysisTaskRepository);

        // Không được thay đổi Analysis.
        verify(analysis, never()).recoverToPending();
    }

    // =====================================================
    // 4. KIỂM TRA KHÔI PHỤC TASK
    // =====================================================

    @Test
    void recoverInterruptedAnalysis_shouldRecoverAllRunningTasks_whenStructureIsValid() {

        // Arrange
        Long analysisId = 5L;

        Analysis analysis = createAnalysis(AnalysisStatus.RUNNING);

        AnalysisTask task1 = createRunningTask();
        AnalysisTask task2 = createRunningTask();

        List<AnalysisTask> runningTasks = List.of(task1, task2);

        stubAnalysis(analysisId, analysis);

        when(integrityService.validateTaskStructure(analysisId))
                .thenReturn(List.of());

        when(analysisTaskRepository.findAllByAnalysis_IdAndStatus(
                analysisId,
                AnalysisTaskStatus.RUNNING
        )).thenReturn(runningTasks);

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertTrue(result);

        // Xác nhận hai Task đều được khôi phục.
        verify(task1).recoverToPending();
        verify(task2).recoverToPending();

        // Xác nhận Analysis được khôi phục.
        verify(analysis).recoverToPending();

        verify(analysisTaskRepository)
                .findAllByAnalysis_IdAndStatus(
                        analysisId,
                        AnalysisTaskStatus.RUNNING
                );
    }

    @Test
    void recoverInterruptedAnalysis_shouldRecoverAnalysis_whenNoRunningTasksExist() {

        // Arrange
        Long analysisId = 6L;

        Analysis analysis = createAnalysis(AnalysisStatus.RUNNING);

        stubAnalysis(analysisId, analysis);

        when(integrityService.validateTaskStructure(analysisId))
                .thenReturn(List.of());

        when(analysisTaskRepository.findAllByAnalysis_IdAndStatus(
                analysisId,
                AnalysisTaskStatus.RUNNING
        )).thenReturn(List.of());

        // Act
        boolean result =
                recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        assertTrue(result);

        // Analysis vẫn phải được khôi phục.
        verify(analysis).recoverToPending();

        // Không có Task để khôi phục.
        verify(analysisTaskRepository)
                .findAllByAnalysis_IdAndStatus(
                        analysisId,
                        AnalysisTaskStatus.RUNNING
                );
    }

    // =====================================================
    // 5. KIỂM TRA PHỤ THUỘC VÀ THỨ TỰ XỬ LÝ
    // =====================================================

    @Test
    void recoverInterruptedAnalysis_shouldValidateStructureBeforeLoadingRunningTasks() {

        // Arrange
        Long analysisId = 7L;

        Analysis analysis = createAnalysis(AnalysisStatus.RUNNING);

        stubAnalysis(analysisId, analysis);

        when(integrityService.validateTaskStructure(analysisId))
                .thenReturn(List.of());

        when(analysisTaskRepository.findAllByAnalysis_IdAndStatus(
                analysisId,
                AnalysisTaskStatus.RUNNING
        )).thenReturn(List.of());

        // Act
        recoveryService.recoverInterruptedAnalysis(analysisId);

        // Assert
        var order = inOrder(
                analysisRepository,
                integrityService,
                analysisTaskRepository
        );

        order.verify(analysisRepository).findByIdWithLock(analysisId);

        order.verify(integrityService)
                .validateTaskStructure(analysisId);

        order.verify(analysisTaskRepository)
                .findAllByAnalysis_IdAndStatus(
                        analysisId,
                        AnalysisTaskStatus.RUNNING
                );
    }
}
