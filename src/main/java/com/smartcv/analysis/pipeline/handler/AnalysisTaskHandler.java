package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

/**
 * Hợp đồng chung cho các bộ xử lý Analysis Task.
 *
 * Mỗi Handler đảm nhiệm một loại Task cụ thể.
 */
public interface AnalysisTaskHandler {

    /**
     * Xác định loại Task mà Handler đảm nhiệm.
     */
    AnalysisTaskType getTaskType();

    /**
     * Thực hiện nghiệp vụ của Task.
     *
     * @param analysisId ID của Analysis cần xử lý.
     */
    void execute(Long analysisId);
}
