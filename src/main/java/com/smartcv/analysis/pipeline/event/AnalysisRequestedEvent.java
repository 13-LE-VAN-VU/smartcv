package com.smartcv.analysis.pipeline.event;

/**
 * Event được phát khi một yêu cầu phân tích CV được tạo thành công.
 *
 * Event chỉ chứa analysisId để Listener xác định Analysis cần xử lý.
 */
public record AnalysisRequestedEvent(long analysisId) {

    public AnalysisRequestedEvent {
        if (analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID must be greater than 0"
            );
        }
    }
}
