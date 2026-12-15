
package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import java.util.Objects;

/**
 * Kết quả thực thi một Analysis Task.
 *
 * Sử dụng record để đảm bảo dữ liệu kết quả bất biến.
 */
public record AnalysisTaskExecutionResult(

        Outcome outcome,

        Long analysisId,

        AnalysisTaskType taskType,

        String errorCode,

        String message

) {

    /**
     * Các trạng thái kết quả thực thi.
     */
    public enum Outcome {
        COMPLETED,
        FAILED,
        NOT_CLAIMED,
        SYSTEM_ERROR
    }

    public AnalysisTaskExecutionResult {
        Objects.requireNonNull(
                outcome,
                "Outcome must not be null"
        );

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }

        Objects.requireNonNull(
                taskType,
                "Task type must not be null"
        );
    }

    public static AnalysisTaskExecutionResult completed(
            Long analysisId,
            AnalysisTaskType taskType,
            String message
    ) {
        return new AnalysisTaskExecutionResult(
                Outcome.COMPLETED,
                analysisId,
                taskType,
                null,
                message
        );
    }

    public static AnalysisTaskExecutionResult failed(
            Long analysisId,
            AnalysisTaskType taskType,
            String errorCode,
            String message
    ) {
        return new AnalysisTaskExecutionResult(
                Outcome.FAILED,
                analysisId,
                taskType,
                errorCode,
                message
        );
    }

    public static AnalysisTaskExecutionResult notClaimed(
            Long analysisId,
            AnalysisTaskType taskType,
            String message
    ) {
        return new AnalysisTaskExecutionResult(
                Outcome.NOT_CLAIMED,
                analysisId,
                taskType,
                null,
                message
        );
    }

    public static AnalysisTaskExecutionResult systemError(
            Long analysisId,
            AnalysisTaskType taskType,
            String errorCode,
            String message
    ) {
        return new AnalysisTaskExecutionResult(
                Outcome.SYSTEM_ERROR,
                analysisId,
                taskType,
                errorCode,
                message
        );
    }
}
