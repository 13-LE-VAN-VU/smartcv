package com.smartcv.admin.dto;

import com.smartcv.persistence.entity.scoring.ScoreConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminScoreConfigResponse(
        Integer version,
        BigDecimal hardSkillWeight,
        BigDecimal relatedSkillWeight,
        BigDecimal softSkillWeight,
        BigDecimal atsWeight,
        String status,
        LocalDateTime createdAt,
        LocalDateTime activatedAt
) {
    public static AdminScoreConfigResponse from(ScoreConfig config) {
        return new AdminScoreConfigResponse(
                config.getVersion(),
                config.getHardSkillWeight(),
                config.getRelatedSkillWeight(),
                config.getSoftSkillWeight(),
                config.getAtsWeight(),
                config.getStatus().name(),
                config.getCreatedAt(),
                config.getActivatedAt()
        );
    }
}
