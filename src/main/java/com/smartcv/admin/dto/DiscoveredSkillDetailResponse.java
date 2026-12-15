package com.smartcv.admin.dto;

import java.util.List;

public record DiscoveredSkillDetailResponse(
        DiscoveredSkillResponse skill,
        List<DiscoveredSkillOccurrenceResponse> occurrences
) {
}
