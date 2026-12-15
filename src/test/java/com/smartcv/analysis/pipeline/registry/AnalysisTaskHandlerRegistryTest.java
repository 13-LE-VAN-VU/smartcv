
package com.smartcv.analysis.pipeline.registry;

import com.smartcv.analysis.pipeline.handler.AnalysisTaskHandler;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisTaskHandlerRegistryTest {

    // =====================================================
    // HELPER METHODS
    // =====================================================

    /**
     * Tạo mock Handler theo TaskType.
     */
    private AnalysisTaskHandler createHandler(
            AnalysisTaskType taskType
    ) {
        AnalysisTaskHandler handler =
                mock(AnalysisTaskHandler.class);

        when(handler.getTaskType()).thenReturn(taskType);

        return handler;
    }

    /**
     * Tạo đầy đủ 7 Handler bắt buộc của Pipeline V1.
     */
    private List<AnalysisTaskHandler> createCompleteHandlers() {

        return new ArrayList<>(List.of(
                createHandler(AnalysisTaskType.CV_STATISTICS),
                createHandler(AnalysisTaskType.SKILL_MATCHING),
                createHandler(AnalysisTaskType.ATS_EVALUATION),
                createHandler(AnalysisTaskType.SEMANTIC_MATCHING),
                createHandler(AnalysisTaskType.CONTEXT_CLASSIFICATION),
                createHandler(AnalysisTaskType.SCORE_CALCULATION),
                createHandler(AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION)
        ));
    }

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    @Test
    void constructor_ShouldRegisterHandler_WhenHandlerIsValid() {

        List<AnalysisTaskHandler> handlers =
                createCompleteHandlers();

        AnalysisTaskHandler handler = handlers.get(0);

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(handlers);

        assertTrue(
                registry.hasHandler(AnalysisTaskType.CV_STATISTICS)
        );

        assertSame(
                handler,
                registry.getRequiredHandler(
                        AnalysisTaskType.CV_STATISTICS
                )
        );
    }

    @Test
    void constructor_ShouldRegisterMultipleHandlers_WhenTaskTypesAreDifferent() {

        List<AnalysisTaskHandler> handlers =
                createCompleteHandlers();

        AnalysisTaskHandler handler1 = handlers.get(0);
        AnalysisTaskHandler handler2 = handlers.get(1);

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(handlers);

        assertTrue(
                registry.hasHandler(AnalysisTaskType.CV_STATISTICS)
        );

        assertTrue(
                registry.hasHandler(AnalysisTaskType.SKILL_MATCHING)
        );

        assertSame(
                handler1,
                registry.getRequiredHandler(
                        AnalysisTaskType.CV_STATISTICS
                )
        );

        assertSame(
                handler2,
                registry.getRequiredHandler(
                        AnalysisTaskType.SKILL_MATCHING
                )
        );
    }

    @Test
    void constructor_ShouldThrowException_WhenDuplicateTaskTypeExists() {

        AnalysisTaskHandler handler1 =
                createHandler(AnalysisTaskType.CV_STATISTICS);

        AnalysisTaskHandler handler2 =
                createHandler(AnalysisTaskType.CV_STATISTICS);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new AnalysisTaskHandlerRegistry(
                        List.of(handler1, handler2)
                )
        );

        assertTrue(
                exception.getMessage().contains(
                        "Duplicate Analysis Task Handler"
                )
        );
    }

    @Test
    void constructor_ShouldThrowException_WhenHandlerIsNull() {

        List<AnalysisTaskHandler> handlers =
                Arrays.asList((AnalysisTaskHandler) null);

        assertThrows(
                NullPointerException.class,
                () -> new AnalysisTaskHandlerRegistry(handlers)
        );
    }

    @Test
    void constructor_ShouldThrowException_WhenHandlerTaskTypeIsNull() {

        AnalysisTaskHandler handler = mock(
                AnalysisTaskHandler.class
        );

        when(handler.getTaskType()).thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> new AnalysisTaskHandlerRegistry(
                        List.of(handler)
                )
        );
    }

    @Test
    void constructor_ShouldThrowException_WhenHandlerListIsEmpty() {

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new AnalysisTaskHandlerRegistry(List.of())
        );

        assertTrue(
                exception.getMessage().contains(
                        "Missing required Analysis Task Handler"
                )
        );
    }

    // =====================================================
    // GET REQUIRED HANDLER
    // =====================================================

    @Test
    void getRequiredHandler_ShouldReturnCorrectHandler_WhenRegistered() {

        List<AnalysisTaskHandler> handlers =
                createCompleteHandlers();

        AnalysisTaskHandler handler = handlers.get(0);

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(handlers);

        AnalysisTaskHandler result =
                registry.getRequiredHandler(
                        AnalysisTaskType.CV_STATISTICS
                );

        assertSame(handler, result);
    }

    @Test
    void getRequiredHandler_ShouldThrowException_WhenHandlerNotRegistered() {

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(
                        createCompleteHandlers()
                );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> registry.getRequiredHandler(
                        AnalysisTaskType.PDF_EXTRACTION
                )
        );

        assertTrue(
                exception.getMessage().contains(
                        "No Analysis Task Handler registered"
                )
        );
    }

    @Test
    void getRequiredHandler_ShouldThrowException_WhenTaskTypeIsNull() {

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(
                        createCompleteHandlers()
                );

        assertThrows(
                NullPointerException.class,
                () -> registry.getRequiredHandler(null)
        );
    }

    // =====================================================
    // HAS HANDLER
    // =====================================================

    @Test
    void hasHandler_ShouldReturnTrue_WhenHandlerIsRegistered() {

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(
                        createCompleteHandlers()
                );

        assertTrue(
                registry.hasHandler(
                        AnalysisTaskType.CV_STATISTICS
                )
        );
    }

    @Test
    void hasHandler_ShouldReturnFalse_WhenHandlerIsNotRegistered() {

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(
                        createCompleteHandlers()
                );

        assertFalse(
                registry.hasHandler(
                        AnalysisTaskType.PDF_EXTRACTION
                )
        );
    }

    @Test
    void hasHandler_ShouldReturnFalse_WhenTaskTypeIsNull() {

        AnalysisTaskHandlerRegistry registry =
                new AnalysisTaskHandlerRegistry(
                        createCompleteHandlers()
                );

        assertFalse(registry.hasHandler(null));
    }
}
