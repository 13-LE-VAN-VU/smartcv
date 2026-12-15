package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.audit.AdminLogResult;
import java.time.LocalDateTime;

/** Một bản ghi lịch sử kiểm duyệt AI Skill Suggestion. */
public record AdminReviewHistoryResponse(
        Long id,
        String actorUsername,
        String actorFullName,
        String actionType,
        Long discoveredSkillId,
        String skillName,
        AdminLogResult result,
        String description,
        String reviewNote,
        String resultingStatus,
        Long resolvedSkillId,
        LocalDateTime createdAt
) {
}
