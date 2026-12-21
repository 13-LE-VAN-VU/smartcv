package com.smartcv.analysis.pipeline.event;

import com.smartcv.analysis.pipeline.AnalysisAsyncDispatcher;
import com.smartcv.analysis.pipeline.AnalysisDispatchResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AnalysisEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisEventListener.class);

    private final AnalysisAsyncDispatcher asyncDispatcher;

    public AnalysisEventListener(
            AnalysisAsyncDispatcher asyncDispatcher
    ) {
        this.asyncDispatcher = asyncDispatcher;
    }

    /**
     * Chỉ gửi Analysis sau khi transaction tạo Analysis commit.
     */
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAnalysisRequested(
            AnalysisRequestedEvent event
    ) {

        long analysisId = event.analysisId();

        log.info(
                "[ANALYSIS-EVENT] Received request. analysisId={}",
                analysisId
        );

        AnalysisDispatchResult result =
                dispatchWithRetry(analysisId);

        switch (result) {

            case SUBMITTED -> log.info(
                    "[ANALYSIS-EVENT] Dispatched analysisId={}",
                    analysisId
            );

            case ALREADY_REGISTERED -> log.debug(
                    "[ANALYSIS-EVENT] Already registered. analysisId={}",
                    analysisId
            );

            case INVALID_TASK_STRUCTURE -> log.error(
                    "[ANALYSIS-EVENT] Invalid Task structure. "
                            + "analysisId={}",
                    analysisId
            );

            case EXECUTOR_REJECTED -> log.warn(
                    "[ANALYSIS-EVENT] Executor rejected Analysis. "
                            + "analysisId={} remains PENDING.",
                    analysisId
            );

            case DISABLED -> log.info(
                    "[ANALYSIS-EVENT] Dispatcher is disabled. "
                            + "analysisId={} remains PENDING.",
                    analysisId
            );

            case SUBMISSION_FAILED -> log.error(
                    "[ANALYSIS-EVENT] Submission failed. "
                            + "analysisId={}",
                    analysisId
            );
        }
    }

    /**
     * Executor quá tải chỉ là tình trạng tạm thời. Chờ sức chứa rồi thử lại
     * thay vì để Analysis PENDING cho đến lần khởi động ứng dụng tiếp theo.
     */
    private AnalysisDispatchResult dispatchWithRetry(long analysisId) {
        AnalysisDispatchResult result =
                asyncDispatcher.dispatch(analysisId);

        while (result == AnalysisDispatchResult.EXECUTOR_REJECTED) {
            log.warn(
                    "[ANALYSIS-EVENT] Executor is full. Waiting for capacity. analysisId={}",
                    analysisId
            );

            if (!asyncDispatcher.waitForExecutorCapacity()) {
                return AnalysisDispatchResult.EXECUTOR_REJECTED;
            }

            result = asyncDispatcher.dispatch(analysisId);
        }

        return result;
    }
}