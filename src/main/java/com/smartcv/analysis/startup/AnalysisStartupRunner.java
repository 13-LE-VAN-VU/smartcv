package com.smartcv.analysis.startup;

import com.smartcv.analysis.pipeline.AnalysisAsyncDispatcher;
import com.smartcv.analysis.pipeline.AnalysisDispatchResult;
import com.smartcv.analysis.service.AnalysisRecoveryService;
import com.smartcv.analysis.service.AnalysisTaskIntegrityService;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.skill.discovery.SkillDiscoveryAsyncDispatcher;
import com.smartcv.skill.discovery.SkillDiscoveryDispatchResult;
import com.smartcv.skill.discovery.SkillDiscoveryPersistenceService;
import com.smartcv.skill.discovery.SkillDiscoveryProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AnalysisStartupRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisStartupRunner.class);

    private static final int BATCH_SIZE = 50;

    private final AnalysisRepository analysisRepository;
    private final AnalysisRecoveryService recoveryService;
    private final AnalysisTaskIntegrityService integrityService;
    private final AnalysisAsyncDispatcher asyncDispatcher;

    private final SkillDiscoveryProperties skillDiscoveryProperties;
    private final SkillDiscoveryPersistenceService skillDiscoveryPersistenceService;
    private final SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher;

    public AnalysisStartupRunner(
            AnalysisRepository analysisRepository,
            AnalysisRecoveryService recoveryService,
            AnalysisTaskIntegrityService integrityService,
            AnalysisAsyncDispatcher asyncDispatcher,
            SkillDiscoveryProperties skillDiscoveryProperties,
            SkillDiscoveryPersistenceService skillDiscoveryPersistenceService,
            SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher
    ) {
        this.analysisRepository = analysisRepository;
        this.recoveryService = recoveryService;
        this.integrityService = integrityService;
        this.asyncDispatcher = asyncDispatcher;

        this.skillDiscoveryProperties = skillDiscoveryProperties;
        this.skillDiscoveryPersistenceService = skillDiscoveryPersistenceService;
        this.skillDiscoveryAsyncDispatcher = skillDiscoveryAsyncDispatcher;
    }

    @Override
    public void run(ApplicationArguments args) {

        log.info("[ANALYSIS-STARTUP] Starting recovery process.");

        // Bước 1: Khôi phục các Analysis bị gián đoạn.
        recoverRunningAnalyses();

        // Bước 2: Recovery Skill Discovery nếu tính năng được bật.
        recoverSkillDiscoveryRunsIfEnabled();

        // Bước 3: Mở Analysis Dispatcher.
        asyncDispatcher.enableDispatching();

        // Bước 4: Đưa các Analysis PENDING vào Executor.
        dispatchPendingAnalyses();

        log.info("[ANALYSIS-STARTUP] Startup recovery completed.");
    }

    /**
     * Recovery các Skill Discovery Run đủ điều kiện.
     *
     * Chỉ xử lý Analysis:
     * - Có ID >= minAnalysisId.
     * - Có trạng thái COMPLETED hoặc PARTIAL.
     *
     * Sử dụng Keyset Pagination theo ID.
     */
    private void recoverSkillDiscoveryRunsIfEnabled() {

        if (!skillDiscoveryProperties.isEnabled()) {
            log.info(
                    "[SKILL-DISCOVERY-STARTUP] Feature is disabled. Skip recovery."
            );
            return;
        }

        long minAnalysisId = skillDiscoveryProperties.getMinAnalysisId();

        if (minAnalysisId <= 0) {
            throw new IllegalStateException(
                    "Skill Discovery is enabled but minAnalysisId must be greater than 0."
            );
        }

        log.info(
                "[SKILL-DISCOVERY-STARTUP] Starting recovery. minAnalysisId={}",
                minAnalysisId
        );

        // Mở Dispatcher trước khi thực hiện Recovery và Dispatch.
        skillDiscoveryAsyncDispatcher.enableDispatching();

        long lastId = minAnalysisId - 1;

        while (true) {

            List<Long> analysisIds;

            try {
                analysisIds =
                        analysisRepository.findNextIdsForSkillDiscovery(
                                minAnalysisId,
                                lastId,
                                List.of(
                                        AnalysisStatus.COMPLETED,
                                        AnalysisStatus.PARTIAL
                                ),
                                PageRequest.of(0, BATCH_SIZE)
                        );
            } catch (RuntimeException exception) {

                log.error(
                        "[SKILL-DISCOVERY-STARTUP] Cannot load eligible Analysis IDs.",
                        exception
                );
                return;
            }

            if (analysisIds.isEmpty()) {
                break;
            }

            for (Long analysisId : analysisIds) {

                if (analysisId == null || analysisId <= 0) {
                    log.error(
                            "[SKILL-DISCOVERY-STARTUP] Invalid Analysis ID returned by repository."
                    );
                    continue;
                }

                try {
                    boolean recovered =
                            skillDiscoveryPersistenceService.recoverRun(analysisId);

                    if (!recovered) {
                        log.debug(
                                "[SKILL-DISCOVERY-STARTUP] No pending recovery required. analysisId={}",
                                analysisId
                        );
                        continue;
                    }

                    dispatchSkillDiscoveryWithRetry(analysisId);

                } catch (RuntimeException exception) {

                    log.error(
                            "[SKILL-DISCOVERY-STARTUP] Recovery failed. analysisId={}",
                            analysisId,
                            exception
                    );
                }
            }

            lastId = analysisIds.get(analysisIds.size() - 1);
        }

        log.info("[SKILL-DISCOVERY-STARTUP] Recovery completed.");
    }

    /**
     * Recovery các Analysis đang RUNNING.
     *
     * Sử dụng Keyset Pagination theo ID.
     */
    private void recoverRunningAnalyses() {

        long lastId = 0L;

        while (true) {

            List<Long> analysisIds =
                    analysisRepository.findNextIdsByStatus(
                            AnalysisStatus.RUNNING,
                            lastId,
                            PageRequest.of(0, BATCH_SIZE)
                    );

            if (analysisIds.isEmpty()) {
                break;
            }

            for (Long analysisId : analysisIds) {

                if (analysisId == null || analysisId <= 0) {
                    throw new IllegalStateException(
                            "Invalid Analysis ID returned by repository"
                    );
                }

                List<String> issues =
                        integrityService.validateTaskStructure(analysisId);

                if (!issues.isEmpty()) {

                    log.error(
                            "[ANALYSIS-STARTUP] Skip invalid Analysis. analysisId={}, issues={}",
                            analysisId,
                            issues
                    );

                    continue;
                }

                boolean recovered =
                        recoveryService.recoverInterruptedAnalysis(analysisId);

                if (recovered) {

                    log.info(
                            "[ANALYSIS-STARTUP] Analysis recovered. analysisId={}",
                            analysisId
                    );

                } else {

                    log.warn(
                            "[ANALYSIS-STARTUP] Analysis was not recovered. analysisId={}",
                            analysisId
                    );
                }
            }

            lastId = analysisIds.get(analysisIds.size() - 1);
        }
    }

    /**
     * Đưa các Analysis PENDING vào Executor.
     */
    private void dispatchPendingAnalyses() {

        long lastId = 0L;

        while (true) {

            List<Long> analysisIds =
                    analysisRepository.findNextIdsByStatus(
                            AnalysisStatus.PENDING,
                            lastId,
                            PageRequest.of(0, BATCH_SIZE)
                    );

            if (analysisIds.isEmpty()) {
                break;
            }

            for (Long analysisId : analysisIds) {

                if (analysisId == null || analysisId <= 0) {
                    throw new IllegalStateException(
                            "Invalid Analysis ID returned by repository"
                    );
                }

                dispatchWithRetry(analysisId);
            }

            lastId = analysisIds.get(analysisIds.size() - 1);
        }
    }

    /**
     * Dispatch Analysis.
     *
     * Nếu Executor từ chối do quá tải:
     * - Chờ sức chứa.
     * - Thử dispatch lại.
     */
    private void dispatchWithRetry(long analysisId) {

        AnalysisDispatchResult result =
                asyncDispatcher.dispatch(analysisId);

        while (result == AnalysisDispatchResult.EXECUTOR_REJECTED) {

            log.warn(
                    "[ANALYSIS-STARTUP] Executor is full. Waiting for capacity. analysisId={}",
                    analysisId
            );

            boolean available =
                    asyncDispatcher.waitForExecutorCapacity();

            if (!available) {

                throw new IllegalStateException(
                        "Executor is unavailable while dispatching analysisId="
                                + analysisId
                );
            }

            result = asyncDispatcher.dispatch(analysisId);
        }

        switch (result) {

            case SUBMITTED -> log.info(
                    "[ANALYSIS-STARTUP] Analysis submitted. analysisId={}",
                    analysisId
            );

            case ALREADY_REGISTERED -> log.info(
                    "[ANALYSIS-STARTUP] Analysis already registered. analysisId={}",
                    analysisId
            );

            case INVALID_TASK_STRUCTURE -> log.error(
                    "[ANALYSIS-STARTUP] Skip invalid Analysis. analysisId={}",
                    analysisId
            );

            case DISABLED -> throw new IllegalStateException(
                    "Dispatcher is disabled while processing analysisId="
                            + analysisId
            );

            case SUBMISSION_FAILED -> throw new IllegalStateException(
                    "Cannot submit Analysis to Executor. analysisId="
                            + analysisId
            );

            case EXECUTOR_REJECTED -> throw new IllegalStateException(
                    "Unexpected executor rejection state."
            );
        }
    }

    /**
     * Dispatch Skill Discovery sau khi Recovery thành công.
     *
     * Executor từ chối do quá tải thì chờ và thử lại.
     * Lỗi Discovery không làm gián đoạn Analysis Startup.
     */
    private void dispatchSkillDiscoveryWithRetry(long analysisId) {

        SkillDiscoveryDispatchResult result =
                skillDiscoveryAsyncDispatcher.dispatch(analysisId);

        while (result == SkillDiscoveryDispatchResult.EXECUTOR_REJECTED) {

            log.warn(
                    "[SKILL-DISCOVERY-STARTUP] Executor is full. Waiting for capacity. analysisId={}",
                    analysisId
            );

            boolean available =
                    skillDiscoveryAsyncDispatcher.waitForExecutorCapacity();

            if (!available) {

                log.error(
                        "[SKILL-DISCOVERY-STARTUP] Executor unavailable. Run remains pending. analysisId={}",
                        analysisId
                );
                return;
            }

            result = skillDiscoveryAsyncDispatcher.dispatch(analysisId);
        }

        switch (result) {

            case SUBMITTED -> log.info(
                    "[SKILL-DISCOVERY-STARTUP] Run submitted. analysisId={}",
                    analysisId
            );

            case ALREADY_REGISTERED -> log.info(
                    "[SKILL-DISCOVERY-STARTUP] Run already registered. analysisId={}",
                    analysisId
            );

            case ALREADY_STARTED -> log.info(
                    "[SKILL-DISCOVERY-STARTUP] Run already started. analysisId={}",
                    analysisId
            );

            case TERMINAL -> log.debug(
                    "[SKILL-DISCOVERY-STARTUP] Run is terminal. analysisId={}",
                    analysisId
            );

            case SKIPPED -> log.debug(
                    "[SKILL-DISCOVERY-STARTUP] Run skipped. analysisId={}",
                    analysisId
            );

            case NOT_ELIGIBLE -> log.debug(
                    "[SKILL-DISCOVERY-STARTUP] Analysis is not eligible. analysisId={}",
                    analysisId
            );

            case DISABLED -> log.warn(
                    "[SKILL-DISCOVERY-STARTUP] Dispatcher is disabled. analysisId={}",
                    analysisId
            );

            case EXECUTOR_REJECTED -> log.error(
                    "[SKILL-DISCOVERY-STARTUP] Executor rejected task. analysisId={}",
                    analysisId
            );

            case SUBMISSION_FAILED -> log.error(
                    "[SKILL-DISCOVERY-STARTUP] Task submission failed. analysisId={}",
                    analysisId
            );
        }
    }
}
