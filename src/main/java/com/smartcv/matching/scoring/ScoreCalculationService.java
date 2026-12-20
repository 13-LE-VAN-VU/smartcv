package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.scoring.ScoreConfig;

import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

@Service
public class ScoreCalculationService {

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100.00");

    private static final int SCORE_SCALE = 2;

    private final AnalysisRepository analysisRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final AtsResultRepository atsResultRepository;

    private final SkillScoreCalculator skillScoreCalculator;
    private final AtsScoreCalculator atsScoreCalculator;

    public ScoreCalculationService(
            AnalysisRepository analysisRepository,
            AnalysisSkillRepository analysisSkillRepository,
            AtsResultRepository atsResultRepository
    ) {
        this.analysisRepository = Objects.requireNonNull(
                analysisRepository
        );

        this.analysisSkillRepository = Objects.requireNonNull(
                analysisSkillRepository
        );

        this.atsResultRepository = Objects.requireNonNull(
                atsResultRepository
        );

        this.skillScoreCalculator = new SkillScoreCalculator();
        this.atsScoreCalculator = new AtsScoreCalculator();
    }

    /**
     * Tính và cập nhật điểm số cho Analysis.
     *
     * @param analysisId ID lượt phân tích
     */
    @Transactional
    public ScoreCalculationOutcome calculateAndUpdate(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }

        // 1. Lấy Analysis.
        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Analysis not found: " + analysisId
                        )
                );

        // 2. Lấy ScoreConfig.
        ScoreConfig scoreConfig = analysis.getScoreConfig();

        if (scoreConfig == null) {
            throw new IllegalStateException(
                    "Analysis does not have a ScoreConfig"
            );
        }

        // 3. Lấy dữ liệu kỹ năng.
        List<AnalysisSkill> analysisSkills =
                analysisSkillRepository
                        .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(
                                analysisId
                        );

        // 4. Lấy dữ liệu ATS.
        List<AtsResult> atsResults =
                atsResultRepository
                        .findAllByAnalysis_IdOrderByCriterionCodeAsc(
                                analysisId
                        );

        // 5. Tính điểm kỹ năng.
        SkillScoreResult skillScores =
                skillScoreCalculator.calculate(analysisSkills);

        // 6. Tính điểm ATS.
        BigDecimal atsScore =
                atsScoreCalculator.calculate(atsResults);

        // 7. Tính TotalScore.
        BigDecimal totalScore = calculateTotalScore(
                skillScores,
                atsScore,
                scoreConfig
        );

        // 8. Cập nhật điểm vào Analysis.
        analysis.updateScores(
                skillScores.hardScore(),
                skillScores.relatedScore(),
                skillScores.softScore(),
                atsScore,
                totalScore
        );

        analysisRepository.save(analysis);

        List<String> incompleteComponents = new java.util.ArrayList<>();
        if (skillScores.hardScore() == null) {
            incompleteComponents.add("Hard Skills");
        }
        if (skillScores.relatedScore() == null) {
            incompleteComponents.add("Related Skills");
        }
        if (skillScores.softScore() == null) {
            incompleteComponents.add("Soft Skills");
        }
        if (atsScore == null) {
            incompleteComponents.add("ATS");
        }

        return new ScoreCalculationOutcome(
                totalScore != null,
                List.copyOf(incompleteComponents)
        );
    }

    /**
     * Tính tổng điểm theo trọng số cố định của bốn thành phần.
     *
     * Cả Hard, Related, Soft và ATS đều bắt buộc phải có điểm.
     * Nếu thiếu bất kỳ thành phần nào, TotalScore trả về NULL;
     * không được chuẩn hóa lại mẫu số theo các thành phần còn lại.
     */
    private BigDecimal calculateTotalScore(
            SkillScoreResult skillScores,
            BigDecimal atsScore,
            ScoreConfig scoreConfig
    ) {

        Objects.requireNonNull(
                skillScores,
                "Skill scores must not be null"
        );

        validateWeights(scoreConfig);

        BigDecimal hardScore = skillScores.hardScore();
        BigDecimal relatedScore = skillScores.relatedScore();
        BigDecimal softScore = skillScores.softScore();

        // Không đủ một trong bốn thành phần thì không tính TotalScore.
        if (hardScore == null
                || relatedScore == null
                || softScore == null
                || atsScore == null) {
            return null;
        }

        BigDecimal weightedSum = hardScore.multiply(
                scoreConfig.getHardSkillWeight()
        ).add(
                relatedScore.multiply(
                        scoreConfig.getRelatedSkillWeight()
                )
        ).add(
                softScore.multiply(
                        scoreConfig.getSoftSkillWeight()
                )
        ).add(
                atsScore.multiply(scoreConfig.getAtsWeight())
        );

        // Tổng trọng số đã được xác thực bằng 100%.
        return weightedSum.divide(
                ONE_HUNDRED,
                SCORE_SCALE,
                RoundingMode.HALF_UP
        );
    }

    /**
     * Kiểm tra bốn trọng số:
     * - Không được NULL.
     * - Phải lớn hơn 0.
     * - Tổng bằng 100%.
     */
    private void validateWeights(ScoreConfig config) {

        BigDecimal hard = config.getHardSkillWeight();
        BigDecimal related = config.getRelatedSkillWeight();
        BigDecimal soft = config.getSoftSkillWeight();
        BigDecimal ats = config.getAtsWeight();

        if (hard == null
                || related == null
                || soft == null
                || ats == null
                || hard.signum() <= 0
                || related.signum() <= 0
                || soft.signum() <= 0
                || ats.signum() <= 0) {

            throw new IllegalStateException(
                    "ScoreConfig thiếu trọng số hợp lệ"
            );
        }

        BigDecimal totalWeight = hard
                .add(related)
                .add(soft)
                .add(ats);

        if (totalWeight.compareTo(ONE_HUNDRED) != 0) {
            throw new IllegalStateException(
                    "Tổng trọng số ScoreConfig phải bằng 100%"
            );
        }
    }
}