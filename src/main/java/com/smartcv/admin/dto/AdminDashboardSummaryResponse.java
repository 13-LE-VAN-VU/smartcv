package com.smartcv.admin.dto;

/** Thống kê Skill Dictionary và AI Skill Suggestions. */
public record AdminDashboardSummaryResponse(
        long totalSkills,
        long hardSkills,
        long softSkills,
        long activeSkills,
        long inactiveSkills,
        long totalDiscoveredSkills,
        long pendingSuggestions,
        long approvedSuggestions,
        long rejectedSuggestions,
        long mergedSuggestions
) {
}
