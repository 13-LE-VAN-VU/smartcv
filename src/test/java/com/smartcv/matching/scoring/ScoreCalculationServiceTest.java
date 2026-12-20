
package com.smartcv.matching.scoring;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.scoring.ScoreConfig;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;

import jakarta.persistence.EntityNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScoreCalculationServiceTest {

    private AnalysisRepository analysisRepository;
    private AnalysisSkillRepository analysisSkillRepository;
    private AtsResultRepository atsResultRepository;

    private ScoreCalculationService service;

    private Analysis analysis;

    @BeforeEach
    void setUp() {

        analysisRepository = mock(AnalysisRepository.class);
        analysisSkillRepository = mock(AnalysisSkillRepository.class);
        atsResultRepository = mock(AtsResultRepository.class);

        service = new ScoreCalculationService(
                analysisRepository,
                analysisSkillRepository,
                atsResultRepository
        );

        User user = new User(
                "Test User",
                "testuser",
                "test@example.com",
                "hashed-password"
        );

        Cv cv = new Cv(
                user,
                "test.pdf",
                "/tmp/test.pdf",
                100L,
                CvExtractionStatus.COMPLETED
        );

        ScoreConfig scoreConfig = new ScoreConfig(
                1,
                new BigDecimal("50.00"),
                new BigDecimal("20.00"),
                new BigDecimal("15.00"),
                new BigDecimal("15.00")
        );

        analysis = new Analysis(user, cv, scoreConfig);
    }

    @Test
    void shouldCalculateAndPersistCorrectTotalScore() {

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
                        SkillType.SOFT,
                        SkillRequirement.PREFERRED,
                        SkillContext.MENTIONED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        List<AtsResult> atsResults = List.of(
                createAtsResult("ATS-01", AtsResultStatus.PASS),
                createAtsResult("ATS-02", AtsResultStatus.WARN),
                createAtsResult("ATS-03", AtsResultStatus.PASS),
                createAtsResult("ATS-04", AtsResultStatus.FAIL)
        );

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));

        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);

        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(atsResults);

        when(analysisRepository.save(analysis))
                .thenReturn(analysis);

        service.calculateAndUpdate(1L);

        // HardScore = 60.00
        assertEquals(
                new BigDecimal("60.00"),
                analysis.getHardSkillScore()
        );

        // RelatedScore = 25.00
        assertEquals(
                new BigDecimal("25.00"),
                analysis.getRelatedSkillScore()
        );

        // SoftScore = 50.00
        assertEquals(
                new BigDecimal("50.00"),
                analysis.getSoftSkillScore()
        );

        // ATSScore = 62.50
        assertEquals(
                new BigDecimal("62.50"),
                analysis.getAtsScore()
        );

        // TotalScore = 51.88
        assertEquals(
                new BigDecimal("51.88"),
                analysis.getTotalScore()
        );

        verify(analysisRepository).save(analysis);
    }

    @Test
    void shouldReturnNullTotalScoreWhenAtsScoreIsMissing() {

        List<AnalysisSkill> skills = List.of(

                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                ),

                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));

        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);

        // Không có đủ bốn tiêu chí ATS.
        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(List.of());

        when(analysisRepository.save(analysis))
                .thenReturn(analysis);

        service.calculateAndUpdate(1L);

        assertNotNull(analysis.getHardSkillScore());
        assertNotNull(analysis.getRelatedSkillScore());
        assertNotNull(analysis.getSoftSkillScore());

        assertNull(analysis.getAtsScore());
        assertNull(analysis.getTotalScore());

        verify(analysisRepository).save(analysis);
    }

    @Test
    void shouldReturnNullTotalScoreWhenSoftSkillGroupIsMissing() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.HARD,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));
        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);
        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(createCompleteAtsResults());
        when(analysisRepository.save(analysis)).thenReturn(analysis);

        service.calculateAndUpdate(1L);

        assertNotNull(analysis.getHardSkillScore());
        assertNotNull(analysis.getRelatedSkillScore());
        assertNull(analysis.getSoftSkillScore());
        assertNotNull(analysis.getAtsScore());
        assertNull(analysis.getTotalScore());
    }

    @Test
    void shouldReturnNullTotalScoreWhenHardSkillGroupsAreMissing() {

        List<AnalysisSkill> skills = List.of(
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));
        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);
        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(createCompleteAtsResults());
        when(analysisRepository.save(analysis)).thenReturn(analysis);

        service.calculateAndUpdate(1L);

        assertNull(analysis.getHardSkillScore());
        assertNull(analysis.getRelatedSkillScore());
        assertNotNull(analysis.getSoftSkillScore());
        assertNotNull(analysis.getAtsScore());
        assertNull(analysis.getTotalScore());
    }

    @Test
    void shouldCalculateTotalScoreWhenRelatedContextIsUnknown() {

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
                        SkillContext.UNKNOWN,
                        SkillMatchStatus.RELATED,
                        true
                ),
                createSkill(
                        SkillType.SOFT,
                        SkillRequirement.REQUIRED,
                        SkillContext.USED,
                        SkillMatchStatus.MATCHED,
                        true
                )
        );

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));
        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);
        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(createCompleteAtsResults());
        when(analysisRepository.save(analysis)).thenReturn(analysis);

        ScoreCalculationOutcome outcome = service.calculateAndUpdate(1L);

        assertNotNull(analysis.getHardSkillScore());
        assertEquals(new BigDecimal("0.00"), analysis.getRelatedSkillScore());
        assertNotNull(analysis.getSoftSkillScore());
        assertNotNull(analysis.getAtsScore());
        assertEquals(new BigDecimal("80.00"), analysis.getTotalScore());
        assertTrue(outcome.complete());
        assertTrue(outcome.incompleteComponents().isEmpty());
    }

    @Test
    void shouldThrowExceptionWhenAnalysisDoesNotExist() {

        when(analysisRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                EntityNotFoundException.class,
                () -> service.calculateAndUpdate(999L)
        );

        verify(analysisSkillRepository, never())
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(anyLong());

        verify(atsResultRepository, never())
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(anyLong());

        verify(analysisRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenScoreConfigIsMissing() {

        Analysis analysisWithoutConfig = mock(Analysis.class);

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysisWithoutConfig));

        when(analysisWithoutConfig.getScoreConfig())
                .thenReturn(null);

        assertThrows(
                IllegalStateException.class,
                () -> service.calculateAndUpdate(1L)
        );

        verify(analysisRepository, never()).save(any());
    }


    private AnalysisSkill createSkill(
            SkillType type,
            SkillRequirement requirement,
            SkillContext context,
            SkillMatchStatus status,
            boolean hasEvidence
    ) {

        Skill skill = new Skill(
                "Test Skill",
                type,
                "Skill used for testing"
        );

        String evidenceText = hasEvidence
                ? "I have experience using this skill"
                : null;

        String evidenceLocation = hasEvidence
                ? "CV"
                : null;

        // RELATED bắt buộc phải có evidence và thông tin semantic.
        if (status == SkillMatchStatus.RELATED) {

            if (!hasEvidence) {
                throw new IllegalArgumentException(
                        "RELATED test skill must have evidence"
                );
            }

            // Khởi tạo MATCHED trước với evidence hợp lệ.
            AnalysisSkill analysisSkill = new AnalysisSkill(
                    analysis,
                    skill,
                    requirement,
                    context,
                    SkillMatchStatus.MATCHED,
                    evidenceText,
                    evidenceLocation
            );

            // Chuyển trạng thái sang RELATED.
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


    private List<AtsResult> createCompleteAtsResults() {
        return List.of(
                createAtsResult("ATS-01", AtsResultStatus.PASS),
                createAtsResult("ATS-02", AtsResultStatus.PASS),
                createAtsResult("ATS-03", AtsResultStatus.PASS),
                createAtsResult("ATS-04", AtsResultStatus.PASS)
        );
    }

    private AtsResult createAtsResult(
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
