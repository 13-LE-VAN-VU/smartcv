package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.skill.SkillType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * Tính điểm Hard Skills, Related Skills và Soft Skills
 * từ kết quả đối sánh giữa CV và JD.
 *
 * Lớp này không truy cập database và không phụ thuộc Spring.
 */
public class SkillScoreCalculator {

    private static final BigDecimal REQUIRED_WEIGHT =
            new BigDecimal("3");

    private static final BigDecimal PREFERRED_WEIGHT =
            new BigDecimal("2");

    private static final BigDecimal UNKNOWN_REQUIREMENT_WEIGHT =
            BigDecimal.ONE;

    private static final BigDecimal USED_COEFFICIENT =
            new BigDecimal("1.00");

    private static final BigDecimal MENTIONED_COEFFICIENT =
            new BigDecimal("0.50");

    private static final BigDecimal LEARNING_COEFFICIENT =
            new BigDecimal("0.25");

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100");

    private static final int SCORE_SCALE = 2;

    /**
     * Tính điểm ba nhóm kỹ năng.
     */
    public SkillScoreResult calculate(
            List<AnalysisSkill> analysisSkills
    ) {
        Objects.requireNonNull(
                analysisSkills,
                "Analysis skills must not be null"
        );

        for (AnalysisSkill skill : analysisSkills) {
            validateSkill(skill);
        }

        return new SkillScoreResult(
                calculateHardScore(analysisSkills),
                calculateRelatedScore(analysisSkills),
                calculateSoftScore(analysisSkills)
        );
    }

    /**
     * Tính điểm Hard Skills.
     */
    private BigDecimal calculateHardScore(
            List<AnalysisSkill> skills
    ) {
        List<AnalysisSkill> hardSkills = skills.stream()
                .filter(skill ->
                        skill.getSkillTypeSnapshot() == SkillType.HARD
                )
                .toList();

        if (hardSkills.isEmpty()) {
            return null;
        }

        BigDecimal numerator = BigDecimal.ZERO;
        BigDecimal denominator = BigDecimal.ZERO;

        for (AnalysisSkill skill : hardSkills) {

            BigDecimal priorityWeight =
                    priorityWeight(skill.getRequirement());

            denominator = denominator.add(priorityWeight);

            if (skill.getMatchStatus() == SkillMatchStatus.MATCHED) {

                BigDecimal contextWeight =
                        contextWeight(skill.getContext());

                if (contextWeight == null) {
                    return null;
                }

                numerator = numerator.add(
                        priorityWeight.multiply(contextWeight)
                );
            }
        }

        return calculatePercentage(numerator, denominator);
    }

    /**
     * RelatedScore chỉ xét Hard Skills chưa MATCHED.
     */
    private BigDecimal calculateRelatedScore(
            List<AnalysisSkill> skills
    ) {
        List<AnalysisSkill> allHardSkills = skills.stream()
                .filter(skill ->
                        skill.getSkillTypeSnapshot() == SkillType.HARD
                )
                .toList();

        if (allHardSkills.isEmpty()) {
            return null;
        }

        List<AnalysisSkill> unmatchedHardSkills =
                allHardSkills.stream()
                        .filter(skill ->
                                skill.getMatchStatus()
                                        != SkillMatchStatus.MATCHED
                        )
                        .toList();

        // Tất cả Hard Skills đã MATCHED.
        if (unmatchedHardSkills.isEmpty()) {
            return ONE_HUNDRED.setScale(
                    SCORE_SCALE,
                    RoundingMode.HALF_UP
            );
        }

        BigDecimal numerator = BigDecimal.ZERO;
        BigDecimal denominator = BigDecimal.ZERO;

        for (AnalysisSkill skill : unmatchedHardSkills) {

            BigDecimal priorityWeight =
                    priorityWeight(skill.getRequirement());

            denominator = denominator.add(priorityWeight);

            if (skill.getMatchStatus() == SkillMatchStatus.RELATED) {

                BigDecimal contextWeight =
                        contextWeight(skill.getContext());

                if (contextWeight == null) {
                    return null;
                }

                numerator = numerator.add(
                        priorityWeight.multiply(contextWeight)
                );
            }

            // MISSING đóng góp 0.
        }

        return calculatePercentage(numerator, denominator);
    }

    /**
     * Tính điểm Soft Skills.
     */
    private BigDecimal calculateSoftScore(
            List<AnalysisSkill> skills
    ) {
        List<AnalysisSkill> softSkills = skills.stream()
                .filter(skill ->
                        skill.getSkillTypeSnapshot() == SkillType.SOFT
                )
                .toList();

        if (softSkills.isEmpty()) {
            return null;
        }

        BigDecimal numerator = BigDecimal.ZERO;
        BigDecimal denominator = BigDecimal.ZERO;

        for (AnalysisSkill skill : softSkills) {

            BigDecimal priorityWeight =
                    priorityWeight(skill.getRequirement());

            denominator = denominator.add(priorityWeight);

            if (skill.getMatchStatus() == SkillMatchStatus.MATCHED) {

                BigDecimal contextWeight =
                        contextWeight(skill.getContext());

                if (contextWeight == null) {
                    return null;
                }

                numerator = numerator.add(
                        priorityWeight.multiply(contextWeight)
                );
            }

            // RELATED đối với Soft Skills không được tính điểm.
        }

        return calculatePercentage(numerator, denominator);
    }

    /**
     * Chuyển tỷ lệ thành điểm phần trăm.
     */
    private BigDecimal calculatePercentage(
            BigDecimal numerator,
            BigDecimal denominator
    ) {
        if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Skill score denominator must be positive"
            );
        }

        return numerator
                .multiply(ONE_HUNDRED)
                .divide(
                        denominator,
                        SCORE_SCALE,
                        RoundingMode.HALF_UP
                );
    }

    /**
     * Trọng số mức độ ưu tiên của kỹ năng.
     */
    private BigDecimal priorityWeight(
            SkillRequirement requirement
    ) {
        return switch (requirement) {
            case REQUIRED -> REQUIRED_WEIGHT;
            case PREFERRED -> PREFERRED_WEIGHT;
            case UNKNOWN -> UNKNOWN_REQUIREMENT_WEIGHT;
        };
    }

    /**
     * Hệ số ngữ cảnh sử dụng kỹ năng.
     *
     * UNKNOWN trả về null vì không đủ dữ liệu đánh giá.
     */
    private BigDecimal contextWeight(
            SkillContext context
    ) {
        return switch (context) {
            case USED -> USED_COEFFICIENT;
            case MENTIONED -> MENTIONED_COEFFICIENT;
            case LEARNING -> LEARNING_COEFFICIENT;
            case UNKNOWN -> null;
        };
    }

    /**
     * Kiểm tra dữ liệu trước khi tính điểm.
     */
    private void validateSkill(AnalysisSkill skill) {

        Objects.requireNonNull(
                skill,
                "Analysis skill item must not be null"
        );

        if (skill.getSkillTypeSnapshot() == null
                || skill.getRequirement() == null
                || skill.getContext() == null
                || skill.getMatchStatus() == null) {

            throw new IllegalArgumentException(
                    "Analysis skill contains incomplete scoring data"
            );
        }

        // MATCHED và RELATED phải có bằng chứng.
        if (skill.getMatchStatus() == SkillMatchStatus.MATCHED
                || skill.getMatchStatus() == SkillMatchStatus.RELATED) {

            if (isBlank(skill.getEvidenceText())
                    || isBlank(skill.getEvidenceLocation())) {

                throw new IllegalArgumentException(
                        "MATCHED/RELATED skill must contain evidence text and location"
                );
            }
        }

        // MISSING không được có bằng chứng.
        if (skill.getMatchStatus() == SkillMatchStatus.MISSING) {

            if (skill.getEvidenceText() != null
                    || skill.getEvidenceLocation() != null) {

                throw new IllegalArgumentException(
                        "MISSING skill must not contain evidence"
                );
            }
        }

        // RELATED phải có đầy đủ thông tin Semantic Matching.
        if (skill.getMatchStatus() == SkillMatchStatus.RELATED) {

            if (isBlank(skill.getRelatedSkillName())
                    || isBlank(skill.getRelationReason())) {

                throw new IllegalArgumentException(
                        "RELATED skill must contain related skill name and relation reason"
                );
            }
        }

        // MATCHED và MISSING không được chứa dữ liệu Semantic Matching.
        if (skill.getMatchStatus() != SkillMatchStatus.RELATED) {

            if (skill.getRelatedSkillName() != null
                    || skill.getRelationReason() != null) {

                throw new IllegalArgumentException(
                        "MATCHED/MISSING skill must not contain semantic matching information"
                );
            }
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}