package com.smartcv.analysis.service;

import com.smartcv.analysis.pipeline.handler.AnalysisTaskHandler;
import com.smartcv.analysis.pipeline.handler.IncompleteScoreCalculationException;
import com.smartcv.analysis.pipeline.registry.AnalysisTaskHandlerRegistry;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import org.springframework.stereotype.Service;

@Service
public class AnalysisTaskExecutionService {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisTaskExecutionService.class);

    private static final String HANDLER_NOT_FOUND =
            "HANDLER_NOT_FOUND";

    private static final String TASK_EXECUTION_FAILED =
            "TASK_EXECUTION_FAILED";

    private static final String SCORE_COMPONENTS_INCOMPLETE =
            "SCORE_COMPONENTS_INCOMPLETE";

    private static final String TASK_CLAIM_FAILED =
            "TASK_CLAIM_FAILED";

    private static final String TASK_RESULT_PERSISTENCE_FAILED =
            "TASK_RESULT_PERSISTENCE_FAILED";

    private final TaskClaimService taskClaimService;

    private final AnalysisTaskHandlerRegistry handlerRegistry;

    private final AnalysisTaskResultService taskResultService;

    public AnalysisTaskExecutionService(
            TaskClaimService taskClaimService,
            AnalysisTaskHandlerRegistry handlerRegistry,
            AnalysisTaskResultService taskResultService
    ) {
        this.taskClaimService = taskClaimService;
        this.handlerRegistry = handlerRegistry;
        this.taskResultService = taskResultService;
    }

    /**
     * Thực thi một Analysis Task.
     *
     * Trình tự:
     * 1. Kiểm tra Handler.
     * 2. Claim Task.
     * 3. Thực thi nghiệp vụ.
     * 4. Ghi nhận kết quả.
     *
     * @param analysisId ID của Analysis.
     * @param taskType loại Task cần thực thi.
     * @return kết quả thực thi Task.
     */
    public AnalysisTaskExecutionResult execute(
            Long analysisId,
            AnalysisTaskType taskType
    ) {

        validateInput(analysisId, taskType);

        // 1. Kiểm tra Handler trước khi Claim Task.
        AnalysisTaskHandler handler;

        try {
            handler = handlerRegistry.getRequiredHandler(taskType);

        } catch (IllegalStateException exception) {

            log.error(
                    "[TASK-EXECUTION] Handler not found: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType,
                    exception
            );

            return AnalysisTaskExecutionResult.systemError(
                    analysisId,
                    taskType,
                    HANDLER_NOT_FOUND,
                    "Không tìm thấy Handler cho Task: " + taskType
            );
        }

        // 2. Nhận quyền xử lý Task.
        boolean claimed;

        try {
            claimed = taskClaimService.claim(
                    analysisId,
                    taskType
            );

        } catch (RuntimeException exception) {

            log.error(
                    "[TASK-EXECUTION] Cannot claim task: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType,
                    exception
            );

            return AnalysisTaskExecutionResult.systemError(
                    analysisId,
                    taskType,
                    TASK_CLAIM_FAILED,
                    getExceptionMessage(exception)
            );
        }

        if (!claimed) {

            log.debug(
                    "[TASK-EXECUTION] Task was not claimed: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType
            );

            return AnalysisTaskExecutionResult.notClaimed(
                    analysisId,
                    taskType,
                    "Task không tồn tại hoặc không còn ở trạng thái PENDING"
            );
        }

        log.info(
                "[TASK-EXECUTION] Claimed task: "
                        + "analysisId={}, taskType={}",
                analysisId,
                taskType
        );

        // 3. Thực thi nghiệp vụ. MDC giúp các request AI bên trong Handler
        // được gắn đúng Analysis và Task mà không thay đổi AiProvider interface.
        String previousAnalysisId = MDC.get("analysisId");
        String previousTaskType = MDC.get("taskType");

        try {
            MDC.put("analysisId", analysisId.toString());
            MDC.put("taskType", taskType.name());

            handler.execute(analysisId);

        } catch (Exception exception) {

            log.error(
                    "[TASK-EXECUTION] Task execution failed: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType,
                    exception
            );

            String errorCode = exception instanceof IncompleteScoreCalculationException
                    ? SCORE_COMPONENTS_INCOMPLETE
                    : TASK_EXECUTION_FAILED;

            return recordFailure(
                    analysisId,
                    taskType,
                    errorCode,
                    getExceptionMessage(exception)
            );

        } finally {
            restoreMdc("analysisId", previousAnalysisId);
            restoreMdc("taskType", previousTaskType);
        }

        // 4. Ghi nhận Task hoàn thành.
        try {
            boolean completed = taskResultService.complete(
                    analysisId,
                    taskType,
                    "Task completed successfully"
            );

            if (!completed) {

                log.error(
                        "[TASK-EXECUTION] Cannot record completion: "
                                + "analysisId={}, taskType={}",
                        analysisId,
                        taskType
                );

                return AnalysisTaskExecutionResult.systemError(
                        analysisId,
                        taskType,
                        TASK_RESULT_PERSISTENCE_FAILED,
                        "Không thể ghi nhận trạng thái COMPLETED"
                );
            }

        } catch (RuntimeException exception) {

            log.error(
                    "[TASK-EXECUTION] Error recording completion: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType,
                    exception
            );

            return AnalysisTaskExecutionResult.systemError(
                    analysisId,
                    taskType,
                    TASK_RESULT_PERSISTENCE_FAILED,
                    getExceptionMessage(exception)
            );
        }

        log.info(
                "[TASK-EXECUTION] Task completed: "
                        + "analysisId={}, taskType={}",
                analysisId,
                taskType
        );

        return AnalysisTaskExecutionResult.completed(
                analysisId,
                taskType,
                "Task completed successfully"
        );
    }

    /**
     * Ghi nhận Task thất bại.
     *
     * Chỉ trả về FAILED khi Database đã ghi nhận thành công.
     */
    private AnalysisTaskExecutionResult recordFailure(
            Long analysisId,
            AnalysisTaskType taskType,
            String errorCode,
            String message
    ) {

        try {
            boolean recorded = taskResultService.fail(
                    analysisId,
                    taskType,
                    errorCode,
                    message
            );

            if (!recorded) {

                return AnalysisTaskExecutionResult.systemError(
                        analysisId,
                        taskType,
                        TASK_RESULT_PERSISTENCE_FAILED,
                        "Không thể ghi nhận trạng thái FAILED"
                );
            }

            return AnalysisTaskExecutionResult.failed(
                    analysisId,
                    taskType,
                    errorCode,
                    message
            );

        } catch (RuntimeException exception) {

            log.error(
                    "[TASK-EXECUTION] Cannot record task failure: "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType,
                    exception
            );

            return AnalysisTaskExecutionResult.systemError(
                    analysisId,
                    taskType,
                    TASK_RESULT_PERSISTENCE_FAILED,
                    getExceptionMessage(exception)
            );
        }
    }

    private void restoreMdc(String key, String previousValue) {
        if (previousValue == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, previousValue);
        }
    }

    /**
     * Kiểm tra tham số đầu vào.
     */
    private void validateInput(
            Long analysisId,
            AnalysisTaskType taskType
    ) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }

        if (taskType == null) {
            throw new IllegalArgumentException(
                    "Task type không được null"
            );
        }
    }

    /**
     * Lấy thông báo lỗi an toàn.
     */
    private String getExceptionMessage(Exception exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Task execution failed: "
                    + exception.getClass().getSimpleName();
        }

        return message;
    }
}
