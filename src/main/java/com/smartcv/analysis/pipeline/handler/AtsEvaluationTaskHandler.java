
package com.smartcv.analysis.pipeline.handler;

import com.smartcv.matching.ats.AtsEvaluationService;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class AtsEvaluationTaskHandler implements AnalysisTaskHandler {

    private final AtsEvaluationService atsEvaluationService;

    public AtsEvaluationTaskHandler(
            AtsEvaluationService atsEvaluationService
    ) {
        this.atsEvaluationService = Objects.requireNonNull(
                atsEvaluationService,
                "AtsEvaluationService must not be null"
        );
    }

    /**
     * Xác định loại Task mà Handler xử lý.
     */
    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.ATS_EVALUATION;
    }

    /**
     * Thực hiện đánh giá ATS cho một Analysis.
     *
     * Nghiệp vụ đánh giá được xử lý bởi AtsEvaluationService.
     * Vòng đời Task do AnalysisTaskExecutionService quản lý.
     */
    @Override
    public void execute(Long analysisId) {

        validateAnalysisId(analysisId);

        atsEvaluationService.evaluate(analysisId);
    }

    /**
     * Kiểm tra Analysis ID hợp lệ.
     */
    private void validateAnalysisId(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }
    }
}
