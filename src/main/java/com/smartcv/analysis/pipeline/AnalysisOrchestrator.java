package com.smartcv.analysis.pipeline;

import com.smartcv.analysis.service.AnalysisFinalizationService;
import com.smartcv.analysis.service.AnalysisTaskExecutionResult;
import com.smartcv.analysis.service.AnalysisTaskExecutionService;
import com.smartcv.analysis.service.AnalysisTaskResultService;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.skill.discovery.SkillDiscoveryAsyncDispatcher;
import com.smartcv.skill.discovery.SkillDiscoveryDispatchResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class AnalysisOrchestrator {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisOrchestrator.class);

    private final AnalysisTaskExecutionService taskExecutionService;
    private final AnalysisTaskResultService taskResultService;
    private final AnalysisFinalizationService finalizationService;
    private final SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher;

    public AnalysisOrchestrator(
            AnalysisTaskExecutionService taskExecutionService,
            AnalysisTaskResultService taskResultService,
            AnalysisFinalizationService finalizationService,
            SkillDiscoveryAsyncDispatcher skillDiscoveryAsyncDispatcher
    ) {
        this.taskExecutionService = taskExecutionService;
        this.taskResultService = taskResultService;
        this.finalizationService = finalizationService;
        this.skillDiscoveryAsyncDispatcher = skillDiscoveryAsyncDispatcher;
    }

    /**
     * Điều phối toàn bộ Task của một Analysis.
     *
     * Hỗ trợ tiếp tục Pipeline dựa trên trạng thái Task
     * đã được lưu trong Database.
     */
    public void execute(Long analysisId) {

        validateAnalysisId(analysisId);

        log.info(
                "[ANALYSIS-ORCHESTRATOR] Starting analysisId={}",
                analysisId
        );

        // 1. CV STATISTICS
        AnalysisTaskStatus cvStatisticsStatus =
                executeTask(
                        analysisId,
                        AnalysisTaskType.CV_STATISTICS
                );

        if (!canContinue(cvStatisticsStatus)) {
            return;
        }

        // 2. SKILL MATCHING
        AnalysisTaskStatus skillMatchingStatus =
                executeTask(
                        analysisId,
                        AnalysisTaskType.SKILL_MATCHING
                );

        if (!canContinue(skillMatchingStatus)) {
            return;
        }

        boolean skillMatchingCompleted =
                isCompleted(skillMatchingStatus);

        // 3. ATS EVALUATION
        // Độc lập với Matching Engine.
        AnalysisTaskStatus atsStatus =
                executeTask(
                        analysisId,
                        AnalysisTaskType.ATS_EVALUATION
                );

        if (!canContinue(atsStatus)) {
            return;
        }

        boolean atsCompleted = isCompleted(atsStatus);

        // 4. SEMANTIC MATCHING
        AnalysisTaskStatus semanticStatus;

        if (skillMatchingCompleted) {

            semanticStatus = executeTask(
                    analysisId,
                    AnalysisTaskType.SEMANTIC_MATCHING
            );

        } else {

            semanticStatus = skipTask(
                    analysisId,
                    AnalysisTaskType.SEMANTIC_MATCHING,
                    "SKILL_MATCHING không hoàn thành."
            );
        }

        if (!canContinue(semanticStatus)) {
            return;
        }

        // Context classification remains useful for direct Java matches
        // even when Semantic Matching is unavailable.
        // Missing skills simply remain UNKNOWN when no semantic relation exists.
        // 5. CONTEXT CLASSIFICATION
        AnalysisTaskStatus contextStatus;

        if (skillMatchingCompleted) {

            contextStatus = executeTask(
                    analysisId,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION
            );

        } else {

            contextStatus = skipTask(
                    analysisId,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION,
                    "SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành."
            );
        }

        if (!canContinue(contextStatus)) {
            return;
        }

        // 6. SCORE CALCULATION
        // Semantic Matching and Context Classification are AI enrichment
        // steps. If either fails, the score calculator can still use the
        // deterministic Java matches and UNKNOWN contexts conservatively.
        // ATS and direct Skill Matching remain mandatory score inputs.
        AnalysisTaskStatus scoreStatus;

        if (skillMatchingCompleted && atsCompleted) {

            scoreStatus = executeTask(
                    analysisId,
                    AnalysisTaskType.SCORE_CALCULATION
            );

        } else {

            scoreStatus = skipTask(
                    analysisId,
                    AnalysisTaskType.SCORE_CALCULATION,
                    "Không có đủ kết quả Java Skill Matching và ATS để tính Match Score."
            );
        }

        if (!canContinue(scoreStatus)) {
            return;
        }

        // 7. CV IMPROVEMENT SUGGESTION
        //
        // Chỉ cần có ít nhất một kết quả hữu ích.
        // CV_STATISTICS và SCORE_CALCULATION không
        // được xem là kết quả hữu ích độc lập.

        boolean hasUsefulResult =
                skillMatchingCompleted
                        || semanticCompleted
                        || contextCompleted
                        || atsCompleted;

        AnalysisTaskStatus suggestionStatus;

        if (hasUsefulResult) {

            suggestionStatus = executeTask(
                    analysisId,
                    AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
            );

        } else {

            suggestionStatus = skipTask(
                    analysisId,
                    AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION,
                    "Không có kết quả phân tích để tạo gợi ý."
            );
        }

        if (!canContinue(suggestionStatus)) {
            return;
        }

        // 8. FINALIZE ANALYSIS
        //
        // Chỉ hoàn tất Analysis khi tất cả Task
        // đã ở trạng thái kết thúc.

        log.info(
                "[ANALYSIS-ORCHESTRATOR] All tasks reached terminal states. "
                        + "Finalizing analysisId={}",
                analysisId
        );

        AnalysisStatus finalStatus =
                finalizationService.finalizeAnalysis(analysisId);

        log.info(
                "[ANALYSIS-ORCHESTRATOR] Analysis finalized. "
                        + "analysisId={}, status={}",
                analysisId,
                finalStatus
        );

        // Chỉ kích hoạt Skill Discovery khi Analysis
        // hoàn thành đầy đủ hoặc có kết quả phân tích một phần.
        if (finalStatus == AnalysisStatus.COMPLETED
                || finalStatus == AnalysisStatus.PARTIAL) {

            try {
                SkillDiscoveryDispatchResult dispatchResult =
                        skillDiscoveryAsyncDispatcher.dispatch(analysisId);

                log.info(
                        "[ANALYSIS-ORCHESTRATOR] Skill Discovery dispatch result. "
                                + "analysisId={}, result={}",
                        analysisId,
                        dispatchResult
                );

            } catch (RuntimeException exception) {

                // Discovery là chức năng độc lập.
                // Không làm thay đổi kết quả Analysis đã Finalize.
                log.error(
                        "[ANALYSIS-ORCHESTRATOR] "
                                + "Could not dispatch Skill Discovery. "
                                + "analysisId={}",
                        analysisId,
                        exception
                );
            }

        } else {

            log.info(
                    "[ANALYSIS-ORCHESTRATOR] Skip Skill Discovery. "
                            + "analysisId={}, status={}",
                    analysisId,
                    finalStatus
            );
        }

        log.info(
                "[ANALYSIS-ORCHESTRATOR] Finished analysisId={}",
                analysisId
        );
    }

    /**
     * Thực thi hoặc tiếp tục một Task.
     *
     * COMPLETED / FAILED / SKIPPED / NOT_APPLICABLE:
     * Không thực thi lại.
     *
     * PENDING:
     * Yêu cầu nhận quyền xử lý và thực thi.
     *
     * RUNNING:
     * Không tự ý nhận quyền hoặc thực thi lại.
     *
     * @return Trạng thái hiện tại sau xử lý.
     *         Trả về null nếu cần dừng điều phối.
     */
    private AnalysisTaskStatus executeTask(
            Long analysisId,
            AnalysisTaskType taskType
    ) {

        AnalysisTaskStatus currentStatus =
                taskResultService.getStatus(
                        analysisId,
                        taskType
                );

        // Task đã kết thúc: sử dụng kết quả cũ.
        if (isTerminal(currentStatus)) {

            log.info(
                    "[ANALYSIS-ORCHESTRATOR] Reusing terminal task. "
                            + "analysisId={}, taskType={}, status={}",
                    analysisId,
                    taskType,
                    currentStatus
            );

            return currentStatus;
        }

        // Task đang được xử lý bởi một worker khác
        // hoặc còn sót lại sau sự cố.
        if (currentStatus == AnalysisTaskStatus.RUNNING) {

            log.warn(
                    "[ANALYSIS-ORCHESTRATOR] Task is RUNNING. "
                            + "Stop orchestration. analysisId={}, taskType={}",
                    analysisId,
                    taskType
            );

            return null;
        }

        // Chỉ Task PENDING mới được thực thi.
        if (currentStatus != AnalysisTaskStatus.PENDING) {
            log.error(
                    "[ANALYSIS-ORCHESTRATOR] Unsupported task status. "
                            + "analysisId={}, taskType={}, status={}",
                    analysisId,
                    taskType,
                    currentStatus
            );

            return null;
        }

        log.info(
                "[ANALYSIS-ORCHESTRATOR] Executing task. "
                        + "analysisId={}, taskType={}",
                analysisId,
                taskType
        );

        AnalysisTaskExecutionResult result =
                taskExecutionService.execute(
                        analysisId,
                        taskType
                );

        Objects.requireNonNull(
                result,
                "Task execution result must not be null"
        );

        switch (result.outcome()) {

            case COMPLETED:
            case FAILED:

                // Đọc lại trạng thái đã được ghi nhận trong DB.
                return readTerminalStatus(
                        analysisId,
                        taskType
                );

            case NOT_CLAIMED:

                // Có thể một worker khác đã nhận Task.
                // Đọc lại trạng thái để tránh dừng nhầm
                // nếu Task đã được xử lý xong.
                AnalysisTaskStatus latestStatus =
                        taskResultService.getStatus(
                                analysisId,
                                taskType
                        );

                if (isTerminal(latestStatus)) {
                    return latestStatus;
                }

                log.warn(
                        "[ANALYSIS-ORCHESTRATOR] Task was not claimed. "
                                + "Stop orchestration. "
                                + "analysisId={}, taskType={}, status={}",
                        analysisId,
                        taskType,
                        latestStatus
                );

                return null;

            case SYSTEM_ERROR:

                log.error(
                        "[ANALYSIS-ORCHESTRATOR] System error. "
                                + "Stop orchestration. "
                                + "analysisId={}, taskType={}, "
                                + "errorCode={}, message={}",
                        result.analysisId(),
                        result.taskType(),
                        result.errorCode(),
                        result.message()
                );

                return null;

            default:

                throw new IllegalStateException(
                        "Unsupported task execution outcome: "
                                + result.outcome()
                );
        }
    }

    /**
     * Skip Task nếu chưa được xử lý.
     *
     * Nếu Task đã kết thúc thì giữ nguyên trạng thái.
     */
    private AnalysisTaskStatus skipTask(
            Long analysisId,
            AnalysisTaskType taskType,
            String message
    ) {

        AnalysisTaskStatus currentStatus =
                taskResultService.getStatus(
                        analysisId,
                        taskType
                );

        // Không thay đổi Task đã kết thúc.
        if (isTerminal(currentStatus)) {

            log.info(
                    "[ANALYSIS-ORCHESTRATOR] Reusing terminal task. "
                            + "analysisId={}, taskType={}, status={}",
                    analysisId,
                    taskType,
                    currentStatus
            );

            return currentStatus;
        }

        // Không can thiệp Task đang RUNNING.
        if (currentStatus == AnalysisTaskStatus.RUNNING) {

            log.warn(
                    "[ANALYSIS-ORCHESTRATOR] Cannot skip RUNNING task. "
                            + "analysisId={}, taskType={}",
                    analysisId,
                    taskType
            );

            return null;
        }

        if (currentStatus != AnalysisTaskStatus.PENDING) {
            return null;
        }

        boolean skipped = taskResultService.skip(
                analysisId,
                taskType,
                message
        );

        // Đọc lại trạng thái để xử lý trường hợp
        // trạng thái thay đổi giữa hai thao tác.
        AnalysisTaskStatus latestStatus =
                taskResultService.getStatus(
                        analysisId,
                        taskType
                );

        if (isTerminal(latestStatus)) {

            log.info(
                    "[ANALYSIS-ORCHESTRATOR] Task skip completed. "
                            + "analysisId={}, taskType={}, status={}",
                    analysisId,
                    taskType,
                    latestStatus
            );

            return latestStatus;
        }

        log.error(
                "[ANALYSIS-ORCHESTRATOR] Could not skip task. "
                        + "analysisId={}, taskType={}, skipped={}, status={}",
                analysisId,
                taskType,
                skipped,
                latestStatus
        );

        return null;
    }

    /**
     * Đọc lại trạng thái sau khi thực thi.
     * Chỉ chấp nhận trạng thái kết thúc.
     */
    private AnalysisTaskStatus readTerminalStatus(
            Long analysisId,
            AnalysisTaskType taskType
    ) {

        AnalysisTaskStatus status =
                taskResultService.getStatus(
                        analysisId,
                        taskType
                );

        if (!isTerminal(status)) {

            log.error(
                    "[ANALYSIS-ORCHESTRATOR] Task result "
                            + "was not persisted as terminal. "
                            + "analysisId={}, taskType={}, status={}",
                    analysisId,
                    taskType,
                    status
            );

            return null;
        }

        return status;
    }

    /**
     * Kiểm tra Task đã ở trạng thái kết thúc hay chưa.
     */
    private boolean isTerminal(AnalysisTaskStatus status) {

        return status == AnalysisTaskStatus.COMPLETED
                || status == AnalysisTaskStatus.FAILED
                || status == AnalysisTaskStatus.SKIPPED
                || status == AnalysisTaskStatus.NOT_APPLICABLE;
    }

    /**
     * Kiểm tra Task hoàn thành thành công.
     */
    private boolean isCompleted(AnalysisTaskStatus status) {
        return status == AnalysisTaskStatus.COMPLETED;
    }

    /**
     * Kiểm tra có thể tiếp tục điều phối hay không.
     */
    private boolean canContinue(AnalysisTaskStatus status) {
        return status != null && isTerminal(status);
    }

    /**
     * Kiểm tra Analysis ID.
     */
    private void validateAnalysisId(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }
    }
}