package com.smartcv.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model cho danh sách lịch sử phân tích của người dùng hiện tại.
 * Không chứa nội dung CV/JD hoặc dữ liệu nhạy cảm.
 */
public record AnalysisHistoryResponse(
        List<AnalysisHistoryItem> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public record AnalysisHistoryItem(
            Long analysisId,
            String status,
            BigDecimal totalScore,
            LocalDateTime createdAt,
            LocalDateTime completedAt,
            String cvFileName,
            String jobTitle
    ) {}
}
