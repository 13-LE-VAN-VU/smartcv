package com.smartcv.analysis.pipeline;

import com.smartcv.analysis.service.AnalysisClaimService;
import com.smartcv.analysis.service.AnalysisTaskIntegrityService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;

@Component
public class AnalysisAsyncDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisAsyncDispatcher.class);

    private final AnalysisClaimService analysisClaimService;
    private final AnalysisTaskIntegrityService taskIntegrityService;
    private final AnalysisOrchestrator analysisOrchestrator;
    private final ThreadPoolTaskExecutor analysisTaskExecutor;

    private final Set<Long> registeredAnalysisIds =
            ConcurrentHashMap.newKeySet();

    /**
     * Chỉ tiếp nhận công việc sau khi Startup Runner
     * hoàn thành Recovery ban đầu.
     */
    private volatile boolean accepting = false;

    public AnalysisAsyncDispatcher(
            AnalysisClaimService analysisClaimService,
            AnalysisTaskIntegrityService taskIntegrityService,
            AnalysisOrchestrator analysisOrchestrator,
            @Qualifier("analysisTaskExecutor")
            ThreadPoolTaskExecutor analysisTaskExecutor
    ) {
        this.analysisClaimService = analysisClaimService;
        this.taskIntegrityService = taskIntegrityService;
        this.analysisOrchestrator = analysisOrchestrator;
        this.analysisTaskExecutor = analysisTaskExecutor;
    }

    /**
     * Mở Dispatcher sau khi Recovery hoàn tất.
     */
    public void enableDispatching() {

        accepting = true;

        log.info(
                "[ANALYSIS-DISPATCHER] Dispatching enabled."
        );
    }

    public boolean isAccepting() {
        return accepting;
    }

    /**
     * Gửi Analysis vào Executor.
     */
    public AnalysisDispatchResult dispatch(long analysisId) {

        validateAnalysisId(analysisId);

        if (!accepting) {

            log.info(
                    "[ANALYSIS-DISPATCHER] Dispatcher disabled. "
                            + "analysisId={}",
                    analysisId
            );

            return AnalysisDispatchResult.DISABLED;
        }

        // Kiểm tra cấu trúc Task.
        List<String> integrityIssues =
                taskIntegrityService.validateTaskStructure(analysisId);

        if (!integrityIssues.isEmpty()) {

            log.error(
                    "[ANALYSIS-DISPATCHER] Invalid Task structure. "
                            + "analysisId={}, issues={}",
                    analysisId,
                    integrityIssues
            );

            return AnalysisDispatchResult.INVALID_TASK_STRUCTURE;
        }

        // Ngăn đăng ký trùng trong cùng JVM.
        boolean registered =
                registeredAnalysisIds.add(analysisId);

        if (!registered) {

            return AnalysisDispatchResult.ALREADY_REGISTERED;
        }

        try {

            analysisTaskExecutor.execute(
                    () -> executeAnalysis(analysisId)
            );

            log.info(
                    "[ANALYSIS-DISPATCHER] Submitted analysisId={}",
                    analysisId
            );

            return AnalysisDispatchResult.SUBMITTED;

        } catch (TaskRejectedException exception) {

            registeredAnalysisIds.remove(analysisId);

            log.warn(
                    "[ANALYSIS-DISPATCHER] Executor rejected "
                            + "analysisId={}",
                    analysisId,
                    exception
            );

            return AnalysisDispatchResult.EXECUTOR_REJECTED;

        } catch (RuntimeException exception) {

            registeredAnalysisIds.remove(analysisId);

            log.error(
                    "[ANALYSIS-DISPATCHER] Submission failed. "
                            + "analysisId={}",
                    analysisId,
                    exception
            );

            return AnalysisDispatchResult.SUBMISSION_FAILED;
        }
    }

    /**
     * Chờ đến khi Executor có sức chứa.
     *
     * @return true nếu Executor còn hoạt động;
     *         false nếu Executor đã shutdown.
     */
    public boolean waitForExecutorCapacity() {

        ThreadPoolExecutor executor =
                analysisTaskExecutor.getThreadPoolExecutor();

        try {

            while (!executor.isShutdown()
                    && executor.getQueue().remainingCapacity() == 0) {

                Thread.sleep(100);
            }

            return !executor.isShutdown();

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            log.error(
                    "[ANALYSIS-DISPATCHER] Interrupted while "
                            + "waiting for Executor capacity."
            );

            return false;
        }
    }

    /**
     * Thực thi Analysis trên thread nền.
     */
    private void executeAnalysis(long analysisId) {

        log.info(
                "[ANALYSIS-DISPATCHER] Processing analysisId={}, thread={}",
                analysisId,
                Thread.currentThread().getName()
        );

        try {

            boolean claimed =
                    analysisClaimService.claim(analysisId);

            if (!claimed) {

                log.warn(
                        "[ANALYSIS-DISPATCHER] Cannot claim "
                                + "analysisId={}",
                        analysisId
                );

                return;
            }

            log.info(
                    "[ANALYSIS-DISPATCHER] Claimed analysisId={}",
                    analysisId
            );

            analysisOrchestrator.execute(analysisId);

            log.info(
                    "[ANALYSIS-DISPATCHER] Pipeline returned. "
                            + "analysisId={}",
                    analysisId
            );

        } catch (RuntimeException exception) {

            log.error(
                    "[ANALYSIS-DISPATCHER] Pipeline failed. "
                            + "analysisId={}",
                    analysisId,
                    exception
            );

        } finally {

            registeredAnalysisIds.remove(analysisId);

            log.debug(
                    "[ANALYSIS-DISPATCHER] Registration released. "
                            + "analysisId={}",
                    analysisId
            );
        }
    }

    private void validateAnalysisId(long analysisId) {

        if (analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID must be greater than 0"
            );
        }
    }
}