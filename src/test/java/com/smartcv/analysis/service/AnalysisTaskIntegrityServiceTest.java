
package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisTaskIntegrityServiceTest {

    private AnalysisTaskRepository analysisTaskRepository;
    private AnalysisTaskIntegrityService integrityService;

    private static final List<AnalysisTaskType> EXPECTED_TASK_TYPES = List.of(
            AnalysisTaskType.CV_STATISTICS,
            AnalysisTaskType.SKILL_MATCHING,
            AnalysisTaskType.SEMANTIC_MATCHING,
            AnalysisTaskType.CONTEXT_CLASSIFICATION,
            AnalysisTaskType.ATS_EVALUATION,
            AnalysisTaskType.SCORE_CALCULATION,
            AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
    );

    @BeforeEach
    void setUp() {
        analysisTaskRepository = mock(AnalysisTaskRepository.class);

        integrityService = new AnalysisTaskIntegrityService(
                analysisTaskRepository
        );
    }

    /**
     * Tạo AnalysisTask giả lập với Task Type tương ứng.
     */
    private AnalysisTask createTask(AnalysisTaskType taskType) {
        AnalysisTask task = mock(AnalysisTask.class);

        when(task.getTaskType()).thenReturn(taskType);

        return task;
    }

    /**
     * Tạo danh sách Task hợp lệ gồm đúng 7 loại.
     */
    private List<AnalysisTask> createValidTasks() {
        return EXPECTED_TASK_TYPES.stream()
                .map(this::createTask)
                .toList();
    }

    // =====================================================
    // 1. KIỂM TRA INPUT
    // =====================================================

    @Test
    void validateTaskStructure_shouldThrowException_whenAnalysisIdIsNull() {
        assertThrows(
                IllegalArgumentException.class,
                () -> integrityService.validateTaskStructure(null)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void validateTaskStructure_shouldThrowException_whenAnalysisIdIsZero() {
        assertThrows(
                IllegalArgumentException.class,
                () -> integrityService.validateTaskStructure(0L)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    @Test
    void validateTaskStructure_shouldThrowException_whenAnalysisIdIsNegative() {
        assertThrows(
                IllegalArgumentException.class,
                () -> integrityService.validateTaskStructure(-1L)
        );

        verifyNoInteractions(analysisTaskRepository);
    }

    // =====================================================
    // 2. KIỂM TRA CẤU TRÚC TASK
    // =====================================================

    @Test
    void validateTaskStructure_shouldReturnEmptyList_whenStructureIsValid() {
        // Arrange
        Long analysisId = 1L;

        // Tạo danh sách trước khi bắt đầu Mockito stubbing.
        List<AnalysisTask> tasks = createValidTasks();

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertTrue(issues.isEmpty());

        verify(analysisTaskRepository)
                .findAllByAnalysis_IdOrderByIdAsc(analysisId);
    }

    @Test
    void validateTaskStructure_shouldReportAllMissingTasks_whenTaskListIsEmpty() {
        // Arrange
        Long analysisId = 2L;

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(List.of());

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertEquals(2, issues.size());

        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains(
                        "Expected exactly 7 tasks but found 0"
                )
        ));

        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains("Missing task types")
        ));
    }

    @Test
    void validateTaskStructure_shouldReportMissingTaskType_whenOneTaskIsMissing() {
        // Arrange
        Long analysisId = 3L;

        List<AnalysisTask> tasks = new ArrayList<>(
                createValidTasks()
        );

        tasks.remove(0);

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains("Missing task types")
        ));

        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains(
                        "Expected exactly 7 tasks but found 6"
                )
        ));
    }

    @Test
    void validateTaskStructure_shouldReportUnexpectedTaskType_whenPdfExtractionExists() {
        // Arrange
        Long analysisId = 4L;

        List<AnalysisTask> tasks = new ArrayList<>(
                createValidTasks()
        );

        tasks.add(createTask(AnalysisTaskType.PDF_EXTRACTION));

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains("Unexpected task types")
                        && issue.contains("PDF_EXTRACTION")
        ));

        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains(
                        "Expected exactly 7 tasks but found 8"
                )
        ));
    }

    @Test
    void validateTaskStructure_shouldReportDuplicateTaskType_whenOneTypeAppearsTwice() {
        // Arrange
        Long analysisId = 5L;

        List<AnalysisTask> tasks = new ArrayList<>(
                createValidTasks()
        );

        // Thay Task cuối bằng Task trùng loại với Task đầu.
        tasks.set(
                tasks.size() - 1,
                createTask(AnalysisTaskType.CV_STATISTICS)
        );

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertFalse(issues.isEmpty());

        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains("Missing task types")
                        && issue.contains("CV_IMPROVEMENT_SUGGESTION")
        ));

        assertFalse(integrityService.isValid(analysisId));
    }

    @Test
    void validateTaskStructure_shouldReportIncorrectTaskCount_whenMoreThanSevenTasksExist() {
        // Arrange
        Long analysisId = 6L;

        List<AnalysisTask> tasks = new ArrayList<>(
                createValidTasks()
        );

        tasks.add(createTask(AnalysisTaskType.CV_STATISTICS));

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        List<String> issues =
                integrityService.validateTaskStructure(analysisId);

        // Assert
        assertTrue(issues.stream().anyMatch(
                issue -> issue.contains(
                        "Expected exactly 7 tasks but found 8"
                )
        ));
    }

    // =====================================================
    // 3. KIỂM TRA PHƯƠNG THỨC isValid()
    // =====================================================

    @Test
    void isValid_shouldReturnTrue_whenStructureIsValid() {
        // Arrange
        Long analysisId = 7L;

        // Tạo danh sách trước khi bắt đầu Mockito stubbing.
        List<AnalysisTask> tasks = createValidTasks();

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(tasks);

        // Act
        boolean result = integrityService.isValid(analysisId);

        // Assert
        assertTrue(result);
    }

    @Test
    void isValid_shouldReturnFalse_whenStructureIsInvalid() {
        // Arrange
        Long analysisId = 8L;

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(analysisId))
                .thenReturn(List.of());

        // Act
        boolean result = integrityService.isValid(analysisId);

        // Assert
        assertFalse(result);
    }
}
