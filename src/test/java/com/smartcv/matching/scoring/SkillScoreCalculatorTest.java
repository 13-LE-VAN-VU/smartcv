
package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SkillScoreCalculatorTest {

    private SkillScoreCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SkillScoreCalculator();
    }

    @Test
    void shouldCalculateHardScoreUsingPriorityAndContext() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.PREFERRED,
                        SkillContext.MENTIONED,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.UNKNOWN,
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.MISSING,
                        false
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        // (3 * 1 + 2 * 0.5 + 1 * 0) / (3 + 2 + 1) * 100
        assertEquals(
                new BigDecimal("66.67"),
                result.hardScore()
        );
    }

    @Test
    void shouldCalculateRelatedScoreOnlyForUnmatchedHardSkills() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.PREFERRED,
                        SkillContext.LEARNING,
                        SkillMatchStatus.RELATED,
                        true
                ),
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.UNKNOWN,
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.MISSING,
                        false
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        // (2 * 0.25 + 1 * 0) / (2 + 1) * 100
        assertEquals(
                new BigDecimal("16.67"),
                result.relatedScore()
        );
    }

    @Test
    void shouldReturnOneHundredWhenAllHardSkillsAreMatched() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.PREFERRED,
                        SkillContext.MENTIONED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        assertEquals(
                new BigDecimal("100.00"),
                result.relatedScore()
        );
    }

    @Test
    void shouldReturnNullWhenThereAreNoHardSkills() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        assertNull(result.hardScore());
        assertNull(result.relatedScore());
    }

    @Test
    void shouldCalculateSoftScoreUsingPriorityAndContext() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.LEARNING,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.PREFERRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                ),
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.UNKNOWN,
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.MISSING,
                        false
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        // (3 * 0.25 + 2 * 1 + 1 * 0) / 6 * 100
        assertEquals(
                new BigDecimal("45.83"),
                result.softScore()
        );
    }

    @Test
    void shouldNotRewardRelatedSoftSkills() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.RELATED,
                        true
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        assertEquals(
                new BigDecimal("0.00"),
                result.softScore()
        );
    }

    @Test
    void shouldTreatUnknownMatchedContextAsZeroContribution() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        assertEquals(new BigDecimal("0.00"), result.hardScore());

        // Tất cả Hard Skills đã MATCHED.
        assertEquals(
                new BigDecimal("100.00"),
                result.relatedScore()
        );
    }

    @Test
    void shouldTreatUnknownRelatedContextAsZeroContribution() {
        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.RELATED,
                        true
                )
        );

        SkillScoreResult result = calculator.calculate(skills);

        assertEquals(new BigDecimal("0.00"), result.relatedScore());
    }

    @Test
    void shouldRejectMatchedSkillWithoutEvidence() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        false
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(skills)
        );
    }

    @Test
    void shouldRejectNullInput() {

        assertThrows(
                NullPointerException.class,
                () -> calculator.calculate(null)
        );
    }

    /**
     * Tạo AnalysisSkill phục vụ kiểm thử.
     *
     * Dữ liệu được tạo trực tiếp, không truy cập database.
     */
    private AnalysisSkill createSkill(
            SkillType type,
            SkillRequirement requirement,
            SkillContext context,
            SkillMatchStatus status,
            boolean hasEvidence
    ) {

        Analysis analysis = mock(Analysis.class);

        Skill skill = new Skill(
                "Test Skill",
                type,
                "Skill used for unit testing"
        );

        String evidenceText = hasEvidence
                ? "I have experience using this skill"
                : null;

        String evidenceLocation = hasEvidence
                ? "CV"
                : null;

        // RELATED phải có evidence và thông tin semantic.
        if (status == SkillMatchStatus.RELATED) {

            if (!hasEvidence) {
                throw new IllegalArgumentException(
                        "RELATED test skill must have evidence"
                );
            }

            // Khởi tạo MATCHED với evidence hợp lệ.
            AnalysisSkill analysisSkill = new AnalysisSkill(
                    analysis,
                    skill,
                    requirement,
                    context,
                    SkillMatchStatus.MATCHED,
                    evidenceText,
                    evidenceLocation
            );

            // Chuyển sang RELATED bằng phương thức của Entity.
            analysisSkill.updateSemanticMatchResult(
                    "Related Test Skill",
                    "The CV contains evidence of a related skill",
                    evidenceText,
                    evidenceLocation
            );

            return analysisSkill;
        }

        return new AnalysisSkill(
                analysis,
                skill,
                requirement,
                context,
                status,
                evidenceText,
                evidenceLocation
        );
    }
}
