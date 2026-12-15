package com.smartcv.skill.discovery;

import com.smartcv.persistence.entity.skill.SuggestedSkillType;

/**
 * Đề xuất tạm thời từ AI. Evidence chỉ dùng để Java xác minh, không được lưu.
 * aiExplanation là giải thích ngắn do AI tạo, không phải trích đoạn CV/JD.
 */
public record SkillDiscoveryProposal(
        String skillName,
        SuggestedSkillType suggestedType,
        String jdEvidence,
        String cvEvidence,
        String aiExplanation
) {
    /** Constructor tương thích với các test/caller cũ trong source hiện tại. */
    public SkillDiscoveryProposal(
            String skillName,
            SuggestedSkillType suggestedType,
            String jdEvidence,
            String cvEvidence
    ) {
        this(skillName, suggestedType, jdEvidence, cvEvidence, null);
    }
}
