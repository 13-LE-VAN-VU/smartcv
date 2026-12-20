
package com.smartcv.analysis.pipeline.handler;

import com.smartcv.matching.scoring.ScoreCalculationService;
import com.smartcv.matching.scoring.ScoreCalculationOutcome;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class ScoreCalculationTaskHandlerTest {

    private static final Long ANALYSIS_ID = 1L;

    @Mock
    private ScoreCalculationService scoreCalculationService;

    private ScoreCalculationTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ScoreCalculationTaskHandler(
                scoreCalculationService
        );
    }

    // 1. Kiểm tra loại Task.
    @Test
    void getTaskType_shouldReturnScoreCalculation() {

        assertEquals(
                AnalysisTaskType.SCORE_CALCULATION,
                handler.getTaskType()
        );
    }

    // 2. Kiểm tra Handler gọi đúng Service.
    @Test
    void execute_shouldDelegateCalculationToService() {

        when(scoreCalculationService.calculateAndUpdate(ANALYSIS_ID))
                .thenReturn(new ScoreCalculationOutcome(true, List.of()));

        handler.execute(ANALYSIS_ID);

        verify(scoreCalculationService)
                .calculateAndUpdate(ANALYSIS_ID);
    }

    @Test
    void execute_shouldRejectIncompleteCalculationOutcome() {
        when(scoreCalculationService.calculateAndUpdate(ANALYSIS_ID))
                .thenReturn(new ScoreCalculationOutcome(false, List.of("Related Skills")));

        IncompleteScoreCalculationException exception = assertThrows(
                IncompleteScoreCalculationException.class,
                () -> handler.execute(ANALYSIS_ID)
        );
        assertTrue(exception.getMessage().contains("Related Skills"));
    }

    // 3. Từ chối Analysis ID null.
    @Test
    void execute_shouldRejectNullAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(null)
        );

        verifyNoInteractions(scoreCalculationService);
    }

    // 4. Từ chối Analysis ID bằng 0 hoặc số âm.
    @Test
    void execute_shouldRejectNonPositiveAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(0L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(-1L)
        );

        verifyNoInteractions(scoreCalculationService);
    }

    // 5. Kiểm tra lỗi từ Service được truyền lên.
    @Test
    void execute_shouldPropagateServiceException() {

        RuntimeException expectedException =
                new IllegalStateException("Calculation failed");

        doThrow(expectedException)
                .when(scoreCalculationService)
                .calculateAndUpdate(ANALYSIS_ID);

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> handler.execute(ANALYSIS_ID)
        );

        assertSame(expectedException, actualException);

        verify(scoreCalculationService)
                .calculateAndUpdate(ANALYSIS_ID);
    }

}
