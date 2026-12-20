package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.matching.scoring.ScoreCalculationService;
import com.smartcv.matching.scoring.ScoreCalculationOutcome;

import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Handler thực hiện tính Match Score cho Analysis.
 *
 * Nhiệm vụ:
 * - Kiểm tra Analysis ID.
 * - Gọi ScoreCalculationService để tính điểm.
 *
 * Không trực tiếp quản lý trạng thái Analysis Task.
 * Việc quản lý trạng thái do AnalysisTaskExecutionService đảm nhiệm.
 */
@Component
public class ScoreCalculationTaskHandler implements AnalysisTaskHandler {

    private final ScoreCalculationService scoreCalculationService;

    public ScoreCalculationTaskHandler(
            ScoreCalculationService scoreCalculationService
    ) {
        this.scoreCalculationService = Objects.requireNonNull(
                scoreCalculationService,
                "ScoreCalculationService must not be null"
        );
    }

    /**
     * Xác định loại Task mà Handler đảm nhiệm.
     */
    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.SCORE_CALCULATION;
    }

    /**
     * Thực hiện tính điểm cho Analysis.
     */
    @Override
    public void execute(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID không hợp lệ"
            );
        }

        // Giao toàn bộ nghiệp vụ tính điểm cho Service.
        // Nếu xảy ra lỗi, để lỗi được truyền lên tầng thực thi Task.
        ScoreCalculationOutcome outcome =
                scoreCalculationService.calculateAndUpdate(analysisId);

        if (outcome == null || !outcome.complete()) {
            throw new IncompleteScoreCalculationException(
                    outcome == null
                            ? java.util.List.of("Không nhận được kết quả tính điểm")
                            : outcome.incompleteComponents()
            );
        }
    }
}
