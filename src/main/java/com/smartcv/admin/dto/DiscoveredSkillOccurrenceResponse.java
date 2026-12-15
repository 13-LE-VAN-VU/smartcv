package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.analysis.AnalysisUnrecognizedSkill;
import com.smartcv.persistence.entity.analysis.SkillDiscoverySource;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;

import java.time.LocalDateTime;

/** Không trả CV, JD hoặc evidence cho Admin. */
public record DiscoveredSkillOccurrenceResponse(
        Long id,
        Long analysisId,
        String skillNameSnapshot,
        SuggestedSkillType suggestedType,
        SkillDiscoverySource source,
        String aiExplanation,
        LocalDateTime createdAt
) {
    public static DiscoveredSkillOccurrenceResponse from(AnalysisUnrecognizedSkill entity) {
        return new DiscoveredSkillOccurrenceResponse(
                entity.getId(), entity.getAnalysis().getId(),
                entity.getSkillNameSnapshot(), entity.getSuggestedType(),
                entity.getSource(), entity.getAiExplanation(), entity.getCreatedAt()
        );
    }
}
