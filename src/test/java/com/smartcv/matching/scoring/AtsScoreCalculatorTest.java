
package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AtsScoreCalculatorTest {

    private AtsScoreCalculator calculator;

    private Analysis analysis;

    @BeforeEach
    void setUp() {
        calculator = new AtsScoreCalculator();
        analysis = mock(Analysis.class);
    }

    @Test
    void shouldCalculateCorrectAverageScore() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-02", AtsResultStatus.WARN),
                createResult("ATS-03", AtsResultStatus.PASS),
                createResult("ATS-04", AtsResultStatus.FAIL)
        );

        BigDecimal score = calculator.calculate(results);

        assertEquals(
                new BigDecimal("62.50"),
                score
        );
    }

    @Test
    void shouldReturnOneHundredWhenAllCriteriaPass() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-02", AtsResultStatus.PASS),
                createResult("ATS-03", AtsResultStatus.PASS),
                createResult("ATS-04", AtsResultStatus.PASS)
        );

        BigDecimal score = calculator.calculate(results);

        assertEquals(
                new BigDecimal("100.00"),
                score
        );
    }

    @Test
    void shouldReturnZeroWhenAllCriteriaFail() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.FAIL),
                createResult("ATS-02", AtsResultStatus.FAIL),
                createResult("ATS-03", AtsResultStatus.FAIL),
                createResult("ATS-04", AtsResultStatus.FAIL)
        );

        BigDecimal score = calculator.calculate(results);

        assertEquals(
                new BigDecimal("0.00"),
                score
        );
    }

    @Test
    void shouldReturnNullWhenOneRequiredCriterionIsMissing() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-02", AtsResultStatus.WARN),
                createResult("ATS-03", AtsResultStatus.PASS)
        );

        BigDecimal score = calculator.calculate(results);

        assertNull(score);
    }

    @Test
    void shouldRejectDuplicateCriterionCode() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-01", AtsResultStatus.WARN),
                createResult("ATS-03", AtsResultStatus.PASS),
                createResult("ATS-04", AtsResultStatus.FAIL)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(results)
        );
    }

    @Test
    void shouldRejectUnknownCriterionCode() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-02", AtsResultStatus.PASS),
                createResult("ATS-03", AtsResultStatus.PASS),
                createResult("ATS-99", AtsResultStatus.PASS)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(results)
        );
    }

    @Test
    void shouldRejectCriterionThatIsNotRequired() {

        List<AtsResult> results = List.of(
                createResult("ATS-01", AtsResultStatus.PASS),
                createResult("ATS-02", AtsResultStatus.PASS),
                createResult("ATS-03", AtsResultStatus.PASS),
                new AtsResult(
                        analysis,
                        "ATS-04",
                        "Term Recognition",
                        AtsResultStatus.PASS,
                        "Test explanation",
                        false
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(results)
        );
    }

    @Test
    void shouldRejectNullInput() {

        assertThrows(
                NullPointerException.class,
                () -> calculator.calculate(null)
        );
    }

    private AtsResult createResult(
            String code,
            AtsResultStatus status
    ) {

        return new AtsResult(
                analysis,
                code,
                "Test criterion " + code,
                status,
                "Test explanation",
                true
        );
    }
}
