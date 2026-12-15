
package com.smartcv.persistence.entity.scoring;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ScoreConfigEntityTest {

    private ScoreConfig createValidConfig() {
        return new ScoreConfig(
                1,
                new BigDecimal("50.00"),
                new BigDecimal("20.00"),
                new BigDecimal("15.00"),
                new BigDecimal("15.00")
        );
    }

    @Test
    void createConfigWithValidWeights() {
        ScoreConfig config = createValidConfig();

        assertEquals(1, config.getVersion());
        assertEquals(
                ScoreConfigStatus.INACTIVE,
                config.getStatus()
        );

        assertEquals(
                new BigDecimal("50.00"),
                config.getHardSkillWeight()
        );
    }

    @Test
    void rejectWeightsWhenTotalIsNot100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ScoreConfig(
                        1,
                        new BigDecimal("50.00"),
                        new BigDecimal("20.00"),
                        new BigDecimal("15.00"),
                        new BigDecimal("10.00")
                )
        );
    }

    @Test
    void rejectWeightEqualToZero() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ScoreConfig(
                        1,
                        BigDecimal.ZERO,
                        new BigDecimal("30.00"),
                        new BigDecimal("30.00"),
                        new BigDecimal("40.00")
                )
        );
    }

    @Test
    void rejectWeightGreaterThan100() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ScoreConfig(
                        1,
                        new BigDecimal("110.00"),
                        BigDecimal.ONE,
                        BigDecimal.ONE,
                        BigDecimal.ONE
                )
        );
    }

    @Test
    void rejectNullWeight() {
        assertThrows(
                NullPointerException.class,
                () -> new ScoreConfig(
                        1,
                        null,
                        new BigDecimal("20.00"),
                        new BigDecimal("30.00"),
                        new BigDecimal("50.00")
                )
        );
    }

    @Test
    void allowUpdatingWeightsWhenConfigHasNeverBeenActivated() {
        ScoreConfig config = createValidConfig();

        config.updateWeights(
                new BigDecimal("40.00"),
                new BigDecimal("25.00"),
                new BigDecimal("20.00"),
                new BigDecimal("15.00")
        );

        assertEquals(
                new BigDecimal("40.00"),
                config.getHardSkillWeight()
        );
    }

    @Test
    void rejectUpdatingWeightsWhenConfigIsActive() {
        ScoreConfig config = createValidConfig();

        config.activate();

        assertThrows(
                IllegalStateException.class,
                () -> config.updateWeights(
                        new BigDecimal("40.00"),
                        new BigDecimal("25.00"),
                        new BigDecimal("20.00"),
                        new BigDecimal("15.00")
                )
        );
    }

    @Test
    void rejectUpdatingWeightsAfterConfigWasDeactivated() {
        ScoreConfig config = createValidConfig();

        config.activate();
        config.deactivate();

        assertEquals(
                ScoreConfigStatus.INACTIVE,
                config.getStatus()
        );

        assertNotNull(config.getActivatedAt());

        assertThrows(
                IllegalStateException.class,
                () -> config.updateWeights(
                        new BigDecimal("40.00"),
                        new BigDecimal("25.00"),
                        new BigDecimal("20.00"),
                        new BigDecimal("15.00")
                )
        );
    }

    @Test
    void activateAndDeactivateConfig() {
        ScoreConfig config = createValidConfig();

        config.activate();

        assertEquals(
                ScoreConfigStatus.ACTIVE,
                config.getStatus()
        );

        assertNotNull(config.getActivatedAt());

        config.deactivate();

        assertEquals(
                ScoreConfigStatus.INACTIVE,
                config.getStatus()
        );

        assertNotNull(config.getActivatedAt());
    }

    @Test
    void activatingConfigTwiceShouldNotChangeFirstActivationTime() {
        ScoreConfig config = createValidConfig();

        config.activate();
        var firstActivationTime = config.getActivatedAt();

        config.activate();

        assertEquals(
                firstActivationTime,
                config.getActivatedAt()
        );
    }
}
