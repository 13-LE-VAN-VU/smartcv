package com.smartcv.persistence.entity.analysis;

import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AnalysisUnrecognizedSkillEntityTest {

    private AnalysisUnrecognizedSkill createValid() {
        return new AnalysisUnrecognizedSkill(
                mock(Analysis.class),
                mock(DiscoveredSkill.class),
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.JD
        );
    }

    @Test
    void createWithValidData() {
        AnalysisUnrecognizedSkill item = createValid();

        assertEquals("Kubernetes", item.getSkillNameSnapshot());
        assertEquals("kubernetes", item.getNormalizedNameSnapshot());
        assertEquals(SuggestedSkillType.HARD, item.getSuggestedType());
        assertEquals(SkillDiscoverySource.JD, item.getSource());
    }

    @Test
    void rejectNullAnalysis() {
        assertThrows(NullPointerException.class,
                () -> new AnalysisUnrecognizedSkill(
                        null, mock(DiscoveredSkill.class), "Kubernetes",
                        "kubernetes", SuggestedSkillType.HARD, SkillDiscoverySource.JD));
    }

    @Test
    void rejectNullDiscoveredSkill() {
        assertThrows(NullPointerException.class,
                () -> new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), null, "Kubernetes",
                        "kubernetes", SuggestedSkillType.HARD, SkillDiscoverySource.JD));
    }

    @Test
    void rejectBlankSnapshot() {
        assertThrows(IllegalArgumentException.class,
                () -> new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), mock(DiscoveredSkill.class), " ",
                        "kubernetes", SuggestedSkillType.HARD, SkillDiscoverySource.JD));
    }

    @Test
    void rejectNullTypeOrSource() {
        assertThrows(NullPointerException.class,
                () -> new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), mock(DiscoveredSkill.class), "Kubernetes",
                        "kubernetes", null, SkillDiscoverySource.JD));
        assertThrows(NullPointerException.class,
                () -> new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), mock(DiscoveredSkill.class), "Kubernetes",
                        "kubernetes", SuggestedSkillType.HARD, null));
    }

    @Test
    void rejectSnapshotLongerThan255Characters() {
        assertThrows(IllegalArgumentException.class,
                () -> new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), mock(DiscoveredSkill.class), "x".repeat(256),
                        "kubernetes", SuggestedSkillType.HARD, SkillDiscoverySource.JD));
    }


    @Test
    void shouldPersistOnlyShortAiExplanation() {
        AnalysisUnrecognizedSkill entity = new AnalysisUnrecognizedSkill(
                mock(Analysis.class), mock(DiscoveredSkill.class), "Docker", "docker",
                SuggestedSkillType.HARD, SkillDiscoverySource.JD,
                "Docker is a containerization technology."
        );
        assertEquals("Docker is a containerization technology.", entity.getAiExplanation());
    }

    @Test
    void shouldRejectAiExplanationLongerThan1000Characters() {
        assertThrows(IllegalArgumentException.class, () ->
                new AnalysisUnrecognizedSkill(
                        mock(Analysis.class), mock(DiscoveredSkill.class), "Docker", "docker",
                        SuggestedSkillType.HARD, SkillDiscoverySource.JD,
                        "x".repeat(1001)
                ));
    }
}
