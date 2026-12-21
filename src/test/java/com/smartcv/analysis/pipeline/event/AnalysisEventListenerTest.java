package com.smartcv.analysis.pipeline.event;

import com.smartcv.analysis.pipeline.AnalysisAsyncDispatcher;
import com.smartcv.analysis.pipeline.AnalysisDispatchResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class AnalysisEventListenerTest {

    private static final long ANALYSIS_ID = 10L;

    private AnalysisAsyncDispatcher asyncDispatcher;
    private AnalysisEventListener listener;

    @BeforeEach
    void setUp() {
        asyncDispatcher = mock(AnalysisAsyncDispatcher.class);
        listener = new AnalysisEventListener(asyncDispatcher);
    }

    @Test
    void shouldRetryWhenExecutorInitiallyRejectsAnalysis() {
        when(asyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(
                        AnalysisDispatchResult.EXECUTOR_REJECTED,
                        AnalysisDispatchResult.SUBMITTED
                );
        when(asyncDispatcher.waitForExecutorCapacity()).thenReturn(true);

        listener.handleAnalysisRequested(
                new AnalysisRequestedEvent(ANALYSIS_ID)
        );

        verify(asyncDispatcher, times(2)).dispatch(ANALYSIS_ID);
        verify(asyncDispatcher).waitForExecutorCapacity();
    }

    @Test
    void shouldStopRetryingWhenExecutorIsUnavailable() {
        when(asyncDispatcher.dispatch(ANALYSIS_ID))
                .thenReturn(AnalysisDispatchResult.EXECUTOR_REJECTED);
        when(asyncDispatcher.waitForExecutorCapacity()).thenReturn(false);

        listener.handleAnalysisRequested(
                new AnalysisRequestedEvent(ANALYSIS_ID)
        );

        verify(asyncDispatcher).dispatch(ANALYSIS_ID);
        verify(asyncDispatcher).waitForExecutorCapacity();
    }
}
