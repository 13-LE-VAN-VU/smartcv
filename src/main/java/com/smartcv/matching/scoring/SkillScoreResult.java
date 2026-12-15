package com.smartcv.matching.scoring;

import java.math.BigDecimal;

/**
 * Kết quả tính ba nhóm điểm kỹ năng.
 *
 * Giá trị null biểu thị nhóm điểm không thể đánh giá
 * hoặc không có dữ liệu.
 */
public record SkillScoreResult(
        BigDecimal hardScore,
        BigDecimal relatedScore,
        BigDecimal softScore
) {
}