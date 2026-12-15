package com.smartcv.analysis.dto;

import java.time.LocalDateTime;

/**
 * Phản hồi sau khi hệ thống tiếp nhận yêu cầu phân tích CV.
 */
public record AnalysisCreateResponse(

        Long analysisId,

        String status,

        String message,

        LocalDateTime createdAt,

        String statusUrl

) {
}
