package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.scoring.ScoreConfig;

import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AnalysisFinalizationService {

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100.00");

    private static final int SCORE_SCALE = 2;

    private static final Set<AnalysisTaskType> CORE_TASKS =
            EnumSet.of(
                    AnalysisTaskType.CV_STATISTICS,
                    AnalysisTaskType.SKILL_MATCHING,
                    AnalysisTaskType.SEMANTIC_MATCHING,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION,
                    AnalysisTaskType.ATS_EVALUATION,
                    AnalysisTaskType.SCORE_CALCULATION
            );

    private static final Set<AnalysisTaskType> USEFUL_RESULT_TASKS =
            EnumSet.of(
                    AnalysisTaskType.SKILL_MATCHING,
                    AnalysisTaskType.SEMANTIC_MATCHING,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION,
                    AnalysisTaskType.ATS_EVALUATION
            );

    private final AnalysisRepository analysisRepository;
    private final AnalysisTaskRepository analysisTaskRepository;

    public AnalysisFinalizationService(
            AnalysisRepository analysisRepository,
            AnalysisTaskRepository analysisTaskRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.analysisTaskRepository = analysisTaskRepository;
    }

    /**
     * Xác định và lưu trạng thái cuối cùng của Analysis.
     */
    @Transactional
    public AnalysisStatus finalizeAnalysis(Long analysisId) {

        validateAnalysisId(analysisId);

        // Khóa Analysis để tránh nhiều transaction Finalize đồng thời.
        Analysis analysis = analysisRepository
                .findByIdWithLock(analysisId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy Analysis ID: " + analysisId
                ));

        // Nếu đã kết thúc thì trả về trạng thái hiện tại.
        if (isFinalStatus(analysis.getStatus())) {
            return analysis.getStatus();
        }

        if (analysis.getStatus() != AnalysisStatus.RUNNING) {
            throw new IllegalStateException(
                    "Chỉ Analysis RUNNING mới được Finalize"
            );
        }

        // Lấy toàn bộ Task.
        List<AnalysisTask> tasks =
                analysisTaskRepository
                        .findAllByAnalysis_IdOrderByIdAsc(analysisId);

        if (tasks.isEmpty()) {
            throw new IllegalStateException(
                    "Analysis chưa có Task để Finalize"
            );
        }

        Map<AnalysisTaskType, AnalysisTaskStatus> taskStatuses =
                new EnumMap<>(AnalysisTaskType.class);

        for (AnalysisTask task : tasks) {
            taskStatuses.put(
                    task.getTaskType(),
                    task.getStatus()
            );
        }

        // Kiểm tra đủ sáu Task cốt lõi.
        if (!taskStatuses.keySet().containsAll(CORE_TASKS)) {
            throw new IllegalStateException(
                    "Analysis thiếu một hoặc nhiều Task cốt lõi"
            );
        }

        // Không Finalize khi vẫn còn Task đang xử lý.
        if (hasUnfinishedTasks(tasks)) {
            throw new IllegalStateException(
                    "Vẫn còn Task PENDING hoặc RUNNING"
            );
        }

        // Kiểm tra trạng thái sáu Task cốt lõi.
        boolean allCoreTasksCompleted =
                areAllCoreTasksCompleted(taskStatuses);

        // Kiểm tra tính đầy đủ và nhất quán của điểm số.
        boolean hasConsistentScores =
                hasCompleteAndConsistentScores(analysis);

        // Kiểm tra có kết quả phân tích hữu ích.
        boolean hasUsefulResult =
                hasUsefulResult(taskStatuses);

        AnalysisStatus finalStatus;

        if (allCoreTasksCompleted && hasConsistentScores) {

            finalStatus = AnalysisStatus.COMPLETED;

        } else if (hasUsefulResult) {

            finalStatus = AnalysisStatus.PARTIAL;

        } else {

            finalStatus = AnalysisStatus.FAILED;
        }

        // Cập nhật trạng thái cuối cùng.
        switch (finalStatus) {
            case COMPLETED -> analysis.markCompleted();
            case PARTIAL -> analysis.markPartial();
            case FAILED -> analysis.markFailed();

            default -> throw new IllegalStateException(
                    "Trạng thái Finalization không hợp lệ"
            );
        }

        return finalStatus;
    }

    /**
     * Kiểm tra còn Task PENDING hoặc RUNNING.
     */
    private boolean hasUnfinishedTasks(
            List<AnalysisTask> tasks
    ) {
        return tasks.stream().anyMatch(task ->
                task.getStatus() == AnalysisTaskStatus.PENDING
                        || task.getStatus() == AnalysisTaskStatus.RUNNING
        );
    }

    /**
     * Kiểm tra sáu Task cốt lõi đều COMPLETED.
     */
    private boolean areAllCoreTasksCompleted(
            Map<AnalysisTaskType, AnalysisTaskStatus> taskStatuses
    ) {
        return CORE_TASKS.stream().allMatch(taskType ->
                taskStatuses.get(taskType)
                        == AnalysisTaskStatus.COMPLETED
        );
    }

    /**
     * Cả bốn điểm thành phần Hard, Related, Soft và ATS đều bắt buộc
     * để Analysis được COMPLETED và có TotalScore.
     * Nếu thiếu bất kỳ điểm thành phần nào, TotalScore phải NULL
     * và Analysis chỉ có thể ở trạng thái PARTIAL khi có kết quả hữu ích.
     */
    private boolean hasCompleteAndConsistentScores(
            Analysis analysis
    ) {

        BigDecimal hardScore = analysis.getHardSkillScore();
        BigDecimal relatedScore = analysis.getRelatedSkillScore();
        BigDecimal softScore = analysis.getSoftSkillScore();
        BigDecimal atsScore = analysis.getAtsScore();
        BigDecimal totalScore = analysis.getTotalScore();

        validateScoreRange(hardScore, "Hard Skills");
        validateScoreRange(relatedScore, "Related Skills");
        validateScoreRange(softScore, "Soft Skills");
        validateScoreRange(atsScore, "ATS");
        validateScoreRange(totalScore, "Total Score");

        boolean hasAllComponents = hardScore != null
                && relatedScore != null
                && softScore != null
                && atsScore != null;

        // Có TotalScore khi thiếu một thành phần là dữ liệu sai lệch.
        if (!hasAllComponents) {
            if (totalScore != null) {
                throw new IllegalStateException(
                        "Dữ liệu không nhất quán: TotalScore tồn tại "
                                + "nhưng thiếu ít nhất một điểm thành phần"
                );
            }

            return false;
        }

        // Đủ bốn thành phần nhưng chưa có TotalScore.
        if (totalScore == null) {
            return false;
        }

        BigDecimal expectedTotal = calculateExpectedTotalScore(analysis);

        if (totalScore.compareTo(expectedTotal) != 0) {
            throw new IllegalStateException(
                    "Tổng điểm không khớp công thức trọng số cố định. "
                            + "Expected: " + expectedTotal
                            + ", Actual: " + totalScore
            );
        }

        return true;
    }

    /**
     * Tính tổng điểm theo trọng số cố định; không bỏ qua thành phần NULL.
     */
    private BigDecimal calculateExpectedTotalScore(
            Analysis analysis
    ) {

        ScoreConfig config = analysis.getScoreConfig();

        if (config == null) {
            throw new IllegalStateException(
                    "Analysis không có ScoreConfig"
            );
        }

        BigDecimal hardWeight = config.getHardSkillWeight();
        BigDecimal relatedWeight = config.getRelatedSkillWeight();
        BigDecimal softWeight = config.getSoftSkillWeight();
        BigDecimal atsWeight = config.getAtsWeight();

        validateWeights(
                hardWeight,
                relatedWeight,
                softWeight,
                atsWeight
        );

        BigDecimal weightedSum = analysis.getHardSkillScore()
                .multiply(hardWeight)
                .add(analysis.getRelatedSkillScore().multiply(relatedWeight))
                .add(analysis.getSoftSkillScore().multiply(softWeight))
                .add(analysis.getAtsScore().multiply(atsWeight));

        return weightedSum.divide(
                ONE_HUNDRED,
                SCORE_SCALE,
                RoundingMode.HALF_UP
        );
    }

    /**
     * Kiểm tra tổng trọng số bằng 100%.
     */
    private void validateWeights(
            BigDecimal hardWeight,
            BigDecimal relatedWeight,
            BigDecimal softWeight,
            BigDecimal atsWeight
    ) {

        if (hardWeight == null
                || relatedWeight == null
                || softWeight == null
                || atsWeight == null
                || hardWeight.signum() <= 0
                || relatedWeight.signum() <= 0
                || softWeight.signum() <= 0
                || atsWeight.signum() <= 0) {

            throw new IllegalStateException(
                    "ScoreConfig thiếu trọng số hợp lệ"
            );
        }

        BigDecimal totalWeight = hardWeight
                .add(relatedWeight)
                .add(softWeight)
                .add(atsWeight);

        if (totalWeight.compareTo(ONE_HUNDRED) != 0) {
            throw new IllegalStateException(
                    "Tổng trọng số ScoreConfig phải bằng 100%"
            );
        }
    }

    /**
     * Kiểm tra điểm nằm trong khoảng 0-100.
     */
    private void validateScoreRange(
            BigDecimal score,
            String scoreName
    ) {

        if (score == null) {
            return;
        }

        if (score.compareTo(ZERO) < 0
                || score.compareTo(ONE_HUNDRED) > 0) {

            throw new IllegalStateException(
                    scoreName + " phải nằm trong khoảng 0-100"
            );
        }
    }

    /**
     * Kiểm tra có kết quả phân tích hữu ích.
     */
    private boolean hasUsefulResult(
            Map<AnalysisTaskType, AnalysisTaskStatus> taskStatuses
    ) {

        return USEFUL_RESULT_TASKS.stream().anyMatch(taskType ->
                taskStatuses.get(taskType)
                        == AnalysisTaskStatus.COMPLETED
        );
    }

    /**
     * Kiểm tra Analysis đã có trạng thái cuối chưa.
     */
    private boolean isFinalStatus(AnalysisStatus status) {

        return status == AnalysisStatus.COMPLETED
                || status == AnalysisStatus.PARTIAL
                || status == AnalysisStatus.FAILED;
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