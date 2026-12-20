package com.smartcv.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SkillRelationshipRequest(
        @NotNull @Positive Long requiredSkillId,
        @NotNull @Positive Long candidateSkillId,
        @NotBlank @Size(max = 50) String relationshipType,
        @NotBlank @Size(max = 2000) String rationale,
        @NotNull @Positive Integer priority
) {
}
