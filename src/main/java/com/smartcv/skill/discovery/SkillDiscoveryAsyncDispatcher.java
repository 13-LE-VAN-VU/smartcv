package com.smartcv.skill.discovery;

import com.smartcv.ai.config.GroqProperties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SkillDiscoveryAsyncDispatcher {

    private static final Logger log =
            LoggerFactory.getLogger(SkillDiscoveryAsyncDispatcher.class);

    private static final String AI_PROVIDER = "groq";

    private final SkillDiscoveryPersistenceService persistenceService;
    private final SkillDiscoveryOrchestrator discoveryOrchestrator;
    private final SkillDiscoveryProperties discoveryProperties;
    private final GroqProperties groqProperties;
    private final ThreadPoolTaskExecutor skillDiscoveryExecutor;

    /**
     * Ngăn một Analysis được đăng ký nhiều lần
     * trong cùng JVM.
     */
    private final Set<Long> registeredAnalysisIds =
            ConcurrentHashMap.newKeySet();

    /**
     * Chỉ tiếp nhận công việc sau khi Startup Runner
     * cho phép Dispatcher hoạt động.
     */
    private volatile boolean accepting = false;

    public SkillDiscoveryAsyncDispatcher(
            SkillDiscoveryPersistenceService persistenceService,
            SkillDiscoveryOrchestrator discoveryOrchestrator,
            SkillDiscoveryProperties discoveryProperties,
            GroqProperties groqProperties,
            @Qualifier("skillDiscoveryExecutor")
            ThreadPoolTaskExecutor skillDiscoveryExecutor
    ) {
        this.persistenceService = persistenceService;
        this.discoveryOrchestrator = discoveryOrchestrator;
        this.discoveryProperties = discoveryProperties;
        this.groqProperties = groqProperties;
        this.skillDiscoveryExecutor = skillDiscoveryExecutor;
    }

    /**
     * Mở Dispatcher sau khi Startup Runner
     * hoàn thành bước Recovery cần thiết.
     */
    public void enableDispatching() {

        accepting = true;

        log.info(
                "[SKILL-DISCOVERY-DISPATCHER] Dispatching enabled."
        );
    }

    public boolean isAccepting() {
        return accepting;
    }

    /**
     * Gửi Skill Discovery Run vào Executor.
     *
     * Phương thức này không trực tiếp thực hiện AI.
     * Việc xử lý được chuyển sang thread nền.
     */
    public SkillDiscoveryDispatchResult dispatch(long analysisId) {

        validateAnalysisId(analysisId);

        // Kiểm tra cấu hình tính năng.
        if (!discoveryProperties.isEnabled()) {

            log.debug(
                    "[SKILL-DISCOVERY-DISPATCHER] Feature disabled. "
                            + "analysisId={}",
                    analysisId
            );

            return SkillDiscoveryDispatchResult.DISABLED;
        }

        // Kiểm tra ngưỡng Analysis ID.
        if (analysisId < discoveryProperties.getMinAnalysisId()) {

            log.debug(
                    "[SKILL-DISCOVERY-DISPATCHER] Analysis below cutoff. "
                            + "analysisId={}, minAnalysisId={}",
                    analysisId,
                    discoveryProperties.getMinAnalysisId()
            );

            return SkillDiscoveryDispatchResult.NOT_ELIGIBLE;
        }

        // Kiểm tra Dispatcher đã được mở hay chưa.
        if (!accepting) {

            log.info(
                    "[SKILL-DISCOVERY-DISPATCHER] Dispatcher disabled. "
                            + "analysisId={}",
                    analysisId
            );

            return SkillDiscoveryDispatchResult.DISABLED;
        }

        // Chống đăng ký trùng trong cùng JVM.
        boolean registered = registeredAnalysisIds.add(analysisId);

        if (!registered) {

            return SkillDiscoveryDispatchResult.ALREADY_REGISTERED;
        }

        /*
         * submitted = true chỉ khi tác vụ đã được gửi thành công
         * vào Executor. Khi đó worker sẽ tự giải phóng đăng ký
         * trong finally của executeSkillDiscovery().
         *
         * Nếu không gửi được (mọi nhánh còn lại), finally của
         * phương thức này sẽ giải phóng ID.
         */
        boolean submitted = false;

        try {

            /*
             * Chuẩn bị Run trong Database.
             *
             * prepareRun() chịu trách nhiệm kiểm tra:
             * - Analysis có đủ điều kiện không.
             * - Run đã tồn tại chưa.
             * - Run đã được bắt đầu chưa.
             * - Run đã kết thúc chưa.
             */
            SkillDiscoveryPersistenceService.PrepareRunResult prepareResult =
                    persistenceService.prepareRun(analysisId);

            switch (prepareResult) {

                case READY_TO_DISPATCH:

                    SkillDiscoveryDispatchResult result =
                            submitTask(analysisId);

                    submitted =
                            result == SkillDiscoveryDispatchResult.SUBMITTED;

                    return result;

                case ALREADY_STARTED:

                    return SkillDiscoveryDispatchResult.ALREADY_STARTED;

                case TERMINAL:

                    return SkillDiscoveryDispatchResult.TERMINAL;

                case SKIPPED:

                    return SkillDiscoveryDispatchResult.SKIPPED;

                case NOT_ELIGIBLE:

                    return SkillDiscoveryDispatchResult.NOT_ELIGIBLE;

                default:

                    log.error(
                            "[SKILL-DISCOVERY-DISPATCHER] "
                                    + "Unknown PrepareRunResult. "
                                    + "analysisId={}, result={}",
                            analysisId,
                            prepareResult
                    );

                    return SkillDiscoveryDispatchResult.SUBMISSION_FAILED;
            }

        } catch (RuntimeException exception) {

            log.error(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Failed to prepare Discovery Run. "
                            + "analysisId={}",
                    analysisId,
                    exception
            );

            return SkillDiscoveryDispatchResult.SUBMISSION_FAILED;

        } finally {

            /*
             * Chỉ giữ đăng ký khi tác vụ đã được gửi thành công.
             *
             * - submitted == true  : worker sẽ tự giải phóng trong
             *                        executeSkillDiscovery().
             * - submitted == false : giải phóng ngay tại đây để
             *                        ID có thể được dispatch lại.
             */
            if (!submitted) {

                registeredAnalysisIds.remove(analysisId);

                log.debug(
                        "[SKILL-DISCOVERY-DISPATCHER] "
                                + "Registration released (not submitted). "
                                + "analysisId={}",
                        analysisId
                );
            }
        }
    }

    /**
     * Gửi tác vụ vào Executor.
     *
     * Không giải phóng registeredAnalysisIds tại đây.
     * Việc giải phóng được xử lý tập trung tại finally
     * của dispatch() (khi chưa submit) hoặc của
     * executeSkillDiscovery() (khi đã submit).
     */
    private SkillDiscoveryDispatchResult submitTask(long analysisId) {

        try {

            skillDiscoveryExecutor.execute(
                    () -> executeSkillDiscovery(analysisId)
            );

            log.info(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Submitted analysisId={}",
                    analysisId
            );

            return SkillDiscoveryDispatchResult.SUBMITTED;

        } catch (TaskRejectedException exception) {

            log.warn(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Executor rejected analysisId={}",
                    analysisId,
                    exception
            );

            /*
             * Không đánh dấu Run FAILED.
             * Run vẫn PENDING và có thể được Recovery
             * ở lần khởi động tiếp theo.
             */
            return SkillDiscoveryDispatchResult.EXECUTOR_REJECTED;

        } catch (RuntimeException exception) {

            log.error(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Submission failed. analysisId={}",
                    analysisId,
                    exception
            );

            return SkillDiscoveryDispatchResult.SUBMISSION_FAILED;
        }
    }

    /**
     * Thực thi Skill Discovery trên thread nền.
     */
    private void executeSkillDiscovery(long analysisId) {

        boolean started = false;

        log.info(
                "[SKILL-DISCOVERY-DISPATCHER] "
                        + "Processing analysisId={}, thread={}",
                analysisId,
                Thread.currentThread().getName()
        );

        try {

            /*
             * Chỉ worker thắng quyền startRun()
             * mới được phép thực hiện AI.
             */
            started = persistenceService.startRun(
                    analysisId,
                    AI_PROVIDER,
                    groqProperties.getModel()
            );

            if (!started) {

                log.info(
                        "[SKILL-DISCOVERY-DISPATCHER] "
                                + "Run was not started. analysisId={}",
                        analysisId
                );

                return;
            }

            // Gọi Skill Discovery Orchestrator.
            discoveryOrchestrator.discover(analysisId);

            // Đánh dấu Run hoàn thành.
            persistenceService.completeRun(analysisId);

            log.info(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Discovery completed. analysisId={}",
                    analysisId
            );

        } catch (RuntimeException exception) {

            log.error(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Discovery failed. analysisId={}",
                    analysisId,
                    exception
            );

            /*
             * Chỉ đánh dấu FAILED nếu Run đã được bắt đầu.
             * Nếu chưa bắt đầu, giữ nguyên trạng thái để
             * Recovery có thể xử lý sau.
             */
            if (started) {

                try {

                    String errorCode =
                            exception.getClass().getSimpleName();

                    persistenceService.failRun(
                            analysisId,
                            errorCode
                    );

                } catch (RuntimeException persistenceException) {

                    log.error(
                            "[SKILL-DISCOVERY-DISPATCHER] "
                                    + "Cannot persist failed Run. "
                                    + "analysisId={}",
                            analysisId,
                            persistenceException
                    );
                }
            }

        } finally {

            registeredAnalysisIds.remove(analysisId);

            log.debug(
                    "[SKILL-DISCOVERY-DISPATCHER] "
                            + "Registration released. analysisId={}",
                    analysisId
            );
        }
    }

    /**
     * Chờ Executor có khả năng tiếp nhận thêm tác vụ.
     *
     * Executor hiện tại:
     * - Core pool size: 1
     * - Max pool size: 1
     * - Queue capacity: 50
     *
     * Trả về false nếu Executor ngừng hoạt động
     * hoặc thread hiện tại bị interrupt.
     */
    public boolean waitForExecutorCapacity() {

        while (accepting) {

            try {

                var executor = skillDiscoveryExecutor.getThreadPoolExecutor();

                if (executor.isShutdown()) {
                    return false;
                }

                // Có worker chưa sử dụng hết hoặc hàng đợi còn chỗ.
                boolean hasWorkerCapacity =
                        executor.getActiveCount() < executor.getMaximumPoolSize();

                boolean hasQueueCapacity =
                        executor.getQueue().remainingCapacity() > 0;

                if (hasWorkerCapacity || hasQueueCapacity) {
                    return true;
                }

                Thread.sleep(100);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();
                return false;

            } catch (IllegalStateException exception) {

                // Executor chưa được khởi tạo hoặc đã bị hủy.
                return false;
            }
        }

        return false;
    }

    private void validateAnalysisId(long analysisId) {

        if (analysisId <= 0) {

            throw new IllegalArgumentException(
                    "Analysis ID must be greater than 0"
            );
        }
    }
}