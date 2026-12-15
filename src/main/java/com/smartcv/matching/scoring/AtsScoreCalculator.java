package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Tính điểm ATS từ kết quả đánh giá bốn tiêu chí cố định.
 *
 * Lớp này không truy cập database và không phụ thuộc Spring.
 */
public class AtsScoreCalculator {

    public static final String ATS_01 = "ATS-01";
    public static final String ATS_02 = "ATS-02";
    public static final String ATS_03 = "ATS-03";
    public static final String ATS_04 = "ATS-04";

    private static final Set<String> REQUIRED_CRITERIA = Set.of(
            ATS_01,
            ATS_02,
            ATS_03,
            ATS_04
    );

    private static final BigDecimal PASS_SCORE =
            new BigDecimal("100");

    private static final BigDecimal WARN_SCORE =
            new BigDecimal("50");

    private static final BigDecimal FAIL_SCORE =
            BigDecimal.ZERO;

    private static final BigDecimal CRITERIA_COUNT =
            new BigDecimal("4");

    private static final int SCORE_SCALE = 2;

    /**
     * Tính ATS Score.
     *
     * @param atsResults kết quả đánh giá các tiêu chí ATS
     * @return điểm ATS từ 0 đến 100, hoặc null nếu thiếu tiêu chí
     */
    public BigDecimal calculate(List<AtsResult> atsResults) {

        Objects.requireNonNull(
                atsResults,
                "ATS results must not be null"
        );

        Map<String, AtsResult> resultByCode = new HashMap<>();

        for (AtsResult result : atsResults) {

            Objects.requireNonNull(
                    result,
                    "ATS result item must not be null"
            );

            String code = result.getCriterionCode();

            if (!REQUIRED_CRITERIA.contains(code)) {
                throw new IllegalArgumentException(
                        "Unknown ATS criterion code: " + code
                );
            }

            if (resultByCode.putIfAbsent(code, result) != null) {
                throw new IllegalArgumentException(
                        "Duplicate ATS criterion code: " + code
                );
            }

            if (!Boolean.TRUE.equals(result.getRequired())) {
                throw new IllegalArgumentException(
                        "ATS V1 criterion must be required: " + code
                );
            }
        }

        BigDecimal totalScore = BigDecimal.ZERO;

        for (String criterionCode : REQUIRED_CRITERIA) {

            AtsResult result = resultByCode.get(criterionCode);

            // Thiếu một tiêu chí bắt buộc:
            // không được tính điểm bằng cách giảm mẫu số.
            if (result == null) {
                return null;
            }

            totalScore = totalScore.add(
                    convertStatusToScore(result.getResult())
            );
        }

        return totalScore.divide(
                CRITERIA_COUNT,
                SCORE_SCALE,
                RoundingMode.HALF_UP
        );
    }

    /**
     * Quy đổi trạng thái ATS thành điểm.
     */
    private BigDecimal convertStatusToScore(
            AtsResultStatus status
    ) {

        Objects.requireNonNull(
                status,
                "ATS result status must not be null"
        );

        return switch (status) {
            case PASS -> PASS_SCORE;
            case WARN -> WARN_SCORE;
            case FAIL -> FAIL_SCORE;
        };
    }
}
