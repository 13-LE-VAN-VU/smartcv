
package com.smartcv.analysis.pipeline.handler;

import com.smartcv.matching.ats.AtsEvaluationService;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtsEvaluationTaskHandlerTest {

    private static final Long ANALYSIS_ID = 1L;

    @Mock
    private AtsEvaluationService atsEvaluationService;

    private AtsEvaluationTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new AtsEvaluationTaskHandler(
                atsEvaluationService
        );
    }

    @Test
    void getTaskType_shouldReturnAtsEvaluation() {

        assertEquals(
                AnalysisTaskType.ATS_EVALUATION,
                handler.getTaskType()
        );
    }

    @Test
    void execute_shouldDelegateToAtsEvaluationService() {

        handler.execute(ANALYSIS_ID);

        verify(atsEvaluationService, times(1))
                .evaluate(ANALYSIS_ID);
    }

    @Test
    void execute_shouldRejectNullAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(null)
        );

        verifyNoInteractions(atsEvaluationService);
    }

    @Test
    void execute_shouldRejectZeroAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(0L)
        );

        verifyNoInteractions(atsEvaluationService);
    }

    @Test
    void execute_shouldRejectNegativeAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(-1L)
        );

        verifyNoInteractions(atsEvaluationService);
    }

    @Test
    void execute_shouldPropagateServiceException() {

        doThrow(new IllegalStateException("ATS evaluation failed"))
                .when(atsEvaluationService)
                .evaluate(ANALYSIS_ID);

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(ANALYSIS_ID)
        );

        verify(atsEvaluationService, times(1))
                .evaluate(ANALYSIS_ID);
    }
}
