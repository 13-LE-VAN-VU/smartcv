package com.smartcv.admin.dto;

/** Thống kê vòng chạy AI Skill Discovery. */
public record AdminDiscoveryRunStatisticsResponse(
        long totalRuns,
        long pending,
        long completed,
        long failed,
        long skipped
) {
}
