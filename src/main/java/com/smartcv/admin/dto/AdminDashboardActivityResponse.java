package com.smartcv.admin.dto;

import java.time.LocalDate;
import java.util.List;

/** Dữ liệu biểu đồ hoạt động kiểm duyệt theo ngày. */
public record AdminDashboardActivityResponse(
        LocalDate from,
        LocalDate to,
        List<DailyReviewActivity> activities
) {
    public record DailyReviewActivity(
            LocalDate date,
            long approveCount,
            long rejectCount,
            long mergeCount,
            long total
    ) {
    }
}
