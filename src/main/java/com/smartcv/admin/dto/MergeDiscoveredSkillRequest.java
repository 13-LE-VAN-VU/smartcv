package com.smartcv.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MergeDiscoveredSkillRequest(
        @NotNull @Positive Long targetSkillId,
        @Size(max = 1000) String reviewNote
) {
}
