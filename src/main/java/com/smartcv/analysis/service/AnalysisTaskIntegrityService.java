package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Kiểm tra cấu trúc Task của một Analysis.
 *
 * Không thay đổi dữ liệu trong database.
 * Không tự tạo, xóa hoặc cập nhật Task.
 */
@Service
public class AnalysisTaskIntegrityService {

    /**
     * Các Task bắt buộc của một Analysis hợp lệ.
     *
     * PDF_EXTRACTION không thuộc pipeline Analysis
     * vì CV đã được trích xuất trong CV Management.
     */
    private static final Set<AnalysisTaskType> EXPECTED_TASK_TYPES =
            EnumSet.of(
                    AnalysisTaskType.CV_STATISTICS,
                    AnalysisTaskType.SKILL_MATCHING,
                    AnalysisTaskType.SEMANTIC_MATCHING,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION,
                    AnalysisTaskType.ATS_EVALUATION,
                    AnalysisTaskType.SCORE_CALCULATION,
                    AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
            );

    private final AnalysisTaskRepository analysisTaskRepository;

    public AnalysisTaskIntegrityService(
            AnalysisTaskRepository analysisTaskRepository
    ) {
        this.analysisTaskRepository = analysisTaskRepository;
    }

    /**
     * Kiểm tra Analysis có đủ và đúng 7 loại Task hay không.
     *
     * @param analysisId ID của Analysis.
     * @return Danh sách lỗi; danh sách rỗng nếu hợp lệ.
     */
    public List<String> validateTaskStructure(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID must be greater than 0"
            );
        }

        List<AnalysisTask> tasks =
                analysisTaskRepository
                        .findAllByAnalysis_IdOrderByIdAsc(analysisId);

        Set<AnalysisTaskType> actualTaskTypes = tasks.stream()
                .map(AnalysisTask::getTaskType)
                .collect(Collectors.toSet());

        Set<AnalysisTaskType> missingTaskTypes =
                EnumSet.copyOf(EXPECTED_TASK_TYPES);

        missingTaskTypes.removeAll(actualTaskTypes);

        Set<AnalysisTaskType> unexpectedTaskTypes =
                actualTaskTypes.isEmpty()
                        ? EnumSet.noneOf(AnalysisTaskType.class)
                        : EnumSet.copyOf(actualTaskTypes);

        unexpectedTaskTypes.removeAll(EXPECTED_TASK_TYPES);

        java.util.ArrayList<String> issues =
                new java.util.ArrayList<>();

        if (tasks.size() != EXPECTED_TASK_TYPES.size()) {
            issues.add(
                    "Expected exactly 7 tasks but found " + tasks.size()
            );
        }

        if (!missingTaskTypes.isEmpty()) {
            issues.add(
                    "Missing task types: " + missingTaskTypes
            );
        }

        if (!unexpectedTaskTypes.isEmpty()) {
            issues.add(
                    "Unexpected task types: " + unexpectedTaskTypes
            );
        }

        return List.copyOf(issues);
    }

    /**
     * Kiểm tra nhanh cấu trúc Task hợp lệ.
     */
    public boolean isValid(Long analysisId) {
        return validateTaskStructure(analysisId).isEmpty();
    }
}
