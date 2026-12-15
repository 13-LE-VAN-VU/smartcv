
package com.smartcv.analysis.pipeline.registry;

import com.smartcv.analysis.pipeline.handler.AnalysisTaskHandler;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnalysisTaskHandlerRegistryCompletenessTest {

    /**
     * Tạo danh sách đủ 7 Handler bắt buộc.
     */
    private List<AnalysisTaskHandler> createCompleteHandlers() {

        List<AnalysisTaskHandler> handlers = new ArrayList<>();

        handlers.add(createHandler(AnalysisTaskType.CV_STATISTICS));
        handlers.add(createHandler(AnalysisTaskType.SKILL_MATCHING));
        handlers.add(createHandler(AnalysisTaskType.ATS_EVALUATION));
        handlers.add(createHandler(AnalysisTaskType.SEMANTIC_MATCHING));
        handlers.add(createHandler(AnalysisTaskType.CONTEXT_CLASSIFICATION));
        handlers.add(createHandler(AnalysisTaskType.SCORE_CALCULATION));
        handlers.add(createHandler(AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION));

        return handlers;
    }

    /**
     * Tạo mock Handler theo TaskType.
     */
    private AnalysisTaskHandler createHandler(
            AnalysisTaskType taskType
    ) {
        AnalysisTaskHandler handler = mock(AnalysisTaskHandler.class);

        when(handler.getTaskType()).thenReturn(taskType);

        return handler;
    }

    @Test
    void constructor_shouldSucceed_whenAllRequiredHandlersExist() {

        List<AnalysisTaskHandler> handlers = createCompleteHandlers();

        assertDoesNotThrow(
                () -> new AnalysisTaskHandlerRegistry(handlers)
        );
    }

    @Test
    void constructor_shouldThrowException_whenOneRequiredHandlerIsMissing() {

        List<AnalysisTaskHandler> handlers = createCompleteHandlers();

        // Loại bỏ Handler ATS_EVALUATION.
        handlers.removeIf(handler ->
                handler.getTaskType() == AnalysisTaskType.ATS_EVALUATION
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new AnalysisTaskHandlerRegistry(handlers)
        );

        assertTrue(
                exception.getMessage().contains("ATS_EVALUATION")
        );
    }

    @Test
    void constructor_shouldThrowException_whenAllHandlersAreMissing() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new AnalysisTaskHandlerRegistry(List.of())
        );

        assertTrue(
                exception.getMessage().contains("Missing required")
        );

        assertTrue(
                exception.getMessage().contains("CV_STATISTICS")
        );

        assertTrue(
                exception.getMessage().contains("CV_IMPROVEMENT_SUGGESTION")
        );
    }

    @Test
    void constructor_shouldSucceed_whenOptionalHandlerIsAlsoRegistered() {

        List<AnalysisTaskHandler> handlers = createCompleteHandlers();

        // PDF_EXTRACTION không thuộc danh sách bắt buộc.
        handlers.add(
                createHandler(AnalysisTaskType.PDF_EXTRACTION)
        );

        assertDoesNotThrow(
                () -> new AnalysisTaskHandlerRegistry(handlers)
        );
    }
}
