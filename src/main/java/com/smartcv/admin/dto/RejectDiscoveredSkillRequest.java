package com.smartcv.admin.dto;

import jakarta.validation.constraints.Size;

public record RejectDiscoveredSkillRequest(
        @Size(max = 1000) String reviewNote
) {
}
