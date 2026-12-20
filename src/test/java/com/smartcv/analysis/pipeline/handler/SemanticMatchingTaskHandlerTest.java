package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillRelationship;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import com.smartcv.persistence.repository.skill.SkillRelationshipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemanticMatchingTaskHandlerTest {

    @Mock private AnalysisRepository analysisRepository;
    @Mock private CvSnapshotRepository cvSnapshotRepository;
    @Mock private JdSnapshotRepository jdSnapshotRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private SkillSynonymRepository skillSynonymRepository;
    @Mock private SkillRelationshipRepository skillRelationshipRepository;
    @Mock private SkillRelationship approvedRelationship;
    @Mock private AiProvider aiProvider;
    @Mock private Analysis analysis;
    @Mock private CvSnapshot cvSnapshot;
    @Mock private JdSnapshot jdSnapshot;
    @Mock private AnalysisSkill missingAnalysisSkill;
    @Mock private AnalysisSkill alsoMissingAnalysisSkill;
    @Mock private Skill missingSkill;
    @Mock private Skill relatedSkill;
    @Mock private Skill eligibleCvSkill;

    private SemanticMatchingTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new SemanticMatchingTaskHandler(
                analysisRepository,
                cvSnapshotRepository,
                jdSnapshotRepository,
                analysisSkillRepository,
                skillRepository,
                skillSynonymRepository,
                skillRelationshipRepository,
                aiProvider,
                new ObjectMapper()
        );
    }

    /**
     * Chỉ khai báo các stubbing cần cho những test thực sự gọi execute(1L).
     * Không đặt stubbing nghiệp vụ trong @BeforeEach để tránh Mockito strict
     * stubbing báo UnnecessaryStubbingException ở các test kiểm tra sớm.
     */
    private void stubValidScenario(String cvText) {
        stubValidScenario(cvText, List.of(missingAnalysisSkill));
    }

    private void stubValidScenario(String cvText, List<AnalysisSkill> missingSkills) {
        stubValidScenario(cvText, missingSkills, List.of(missingSkill, relatedSkill));
    }

    private void stubValidScenario(
            String cvText,
            List<AnalysisSkill> missingSkills,
            List<Skill> activeSkills
    ) {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(cvSnapshot));
        when(jdSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(jdSnapshot));
        when(cvSnapshot.getExtractionStatus())
                .thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn(cvText);
        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java.");

        when(missingAnalysisSkill.getSkillTypeSnapshot())
                .thenReturn(SkillType.HARD);

        when(missingSkill.getId()).thenReturn(10L);
        when(missingSkill.getName()).thenReturn("Java");
        when(missingSkill.getType()).thenReturn(SkillType.HARD);
        when(missingSkill.getStatus()).thenReturn(SkillStatus.ACTIVE);

        when(relatedSkill.getId()).thenReturn(20L);
        when(relatedSkill.getName()).thenReturn("Spring Boot");
        when(relatedSkill.getType()).thenReturn(SkillType.HARD);
        when(relatedSkill.getStatus()).thenReturn(SkillStatus.ACTIVE);

        when(analysisSkillRepository.findAllByAnalysis_IdAndMatchStatus(
                1L, SkillMatchStatus.MISSING
        )).thenReturn(missingSkills);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(activeSkills);
        when(skillSynonymRepository.findAll()).thenReturn(List.of());
        org.mockito.Mockito.lenient().when(approvedRelationship.getRequiredSkill()).thenReturn(missingSkill);
        org.mockito.Mockito.lenient().when(approvedRelationship.getCandidateSkill()).thenReturn(relatedSkill);
        org.mockito.Mockito.lenient().when(approvedRelationship.getRelationshipType()).thenReturn("RELATED_TO");
        org.mockito.Mockito.lenient().when(approvedRelationship.getRationale()).thenReturn(
                "Verified catalog rationale: Spring Boot is an application framework in the Java ecosystem."
        );
        org.mockito.Mockito.lenient().when(approvedRelationship.getPriority()).thenReturn((short) 1);
        org.mockito.Mockito.lenient().when(skillRelationshipRepository
                .findAllByRequiredSkill_IdInAndCandidateSkill_IdInAndStatusOrderByPriorityAscIdAsc(
                        org.mockito.ArgumentMatchers.anyCollection(),
                        org.mockito.ArgumentMatchers.anyCollection(),
                        eq(SkillRelationshipStatus.ACTIVE)
                )).thenReturn(List.of(approvedRelationship));
    }

    private void stubMissingSkillDetails() {
        when(missingAnalysisSkill.getSkill()).thenReturn(missingSkill);
        when(missingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Java");
        when(missingAnalysisSkill.getRequirement())
                .thenReturn(SkillRequirement.REQUIRED);
    }

    @Test
    void shouldReturnCorrectTaskType() {
        assertEquals(AnalysisTaskType.SEMANTIC_MATCHING, handler.getTaskType());
    }

    @Test
    void shouldUpdateMissingSkillWhenAiProposalIsVerifiedByBackend() {
        stubValidScenario("Developed REST APIs using Spring Boot for enterprise applications.");
        stubMissingSkillDetails();
        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "matches": [
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 20,
                      "relationReason": "Spring Boot is a Java-based framework used to build Java applications."
                    }
                  ]
                }
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"),
                contains("Verified catalog rationale"),
                contains("Spring Boot"),
                eq("CV")
        );
        verify(analysisSkillRepository).saveAll(List.of(missingAnalysisSkill));
    }

    @Test
    void shouldNotCallAiWhenNoRelatedDictionarySkillAppearsInCv() {
        stubValidScenario("Worked with databases and REST APIs.");

        handler.execute(1L);

        verifyNoInteractions(aiProvider);
        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldIgnoreAiProposalWithSkillIdOutsideVerifiedCvCandidates() {
        stubValidScenario("Developed REST APIs using Spring Boot for enterprise applications.");
        stubMissingSkillDetails();
        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "matches": [
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 999,
                      "relationReason": "A reason that sounds plausible but is not verifiable."
                    }
                  ]
                }
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldRejectRelatedSkillThatIsAlsoMarkedAsMissing() {
        // Spring Boot có xuất hiện trong CV nhưng đồng thời đang được đánh dấu
        // MISSING trong AnalysisSkill, nên không thuộc tập cvInputs gửi cho AI.
        when(alsoMissingAnalysisSkill.getSkillTypeSnapshot())
                .thenReturn(SkillType.HARD);
        when(alsoMissingAnalysisSkill.getSkill()).thenReturn(relatedSkill);
        when(alsoMissingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Spring Boot");
        when(alsoMissingAnalysisSkill.getRequirement())
                .thenReturn(SkillRequirement.REQUIRED);

        when(eligibleCvSkill.getId()).thenReturn(30L);
        when(eligibleCvSkill.getName()).thenReturn("MySQL");
        when(eligibleCvSkill.getType()).thenReturn(SkillType.HARD);

        // MySQL là ứng viên hợp lệ để AI được gọi; Spring Boot vẫn xuất hiện
        // trong CV nhưng đang MISSING nên không được phép làm relatedSkill.
        stubValidScenario(
                "Developed REST APIs using Spring Boot and MySQL for enterprise applications.",
                List.of(missingAnalysisSkill, alsoMissingAnalysisSkill),
                List.of(missingSkill, relatedSkill, eligibleCvSkill)
        );
        stubMissingSkillDetails();

        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "matches": [
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 20,
                      "relationReason": "Spring Boot is a Java-based framework used to build Java applications."
                    }
                  ]
                }
                """);

        handler.execute(1L);

        verifyNoInteractions(aiProvider);
        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(alsoMissingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }


    @Test
    void shouldBuildSemanticPromptWithMissingSkillsInStableOrder() {
        when(alsoMissingAnalysisSkill.getSkillTypeSnapshot())
                .thenReturn(SkillType.HARD);
        when(alsoMissingAnalysisSkill.getSkill()).thenReturn(relatedSkill);
        when(alsoMissingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Alpha");
        when(alsoMissingAnalysisSkill.getRequirement())
                .thenReturn(SkillRequirement.REQUIRED);

        when(eligibleCvSkill.getId()).thenReturn(30L);
        when(eligibleCvSkill.getName()).thenReturn("MySQL");
        when(eligibleCvSkill.getType()).thenReturn(SkillType.HARD);
        when(eligibleCvSkill.getStatus()).thenReturn(SkillStatus.ACTIVE);

        // Repository trả về thứ tự ngược với thứ tự mong muốn.
        stubValidScenario(
                "Worked with Spring Boot and MySQL in backend projects.",
                List.of(missingAnalysisSkill, alsoMissingAnalysisSkill),
                List.of(missingSkill, relatedSkill, eligibleCvSkill)
        );
        stubMissingSkillDetails();
        when(approvedRelationship.getCandidateSkill()).thenReturn(eligibleCvSkill);
        when(approvedRelationship.getRationale()).thenReturn("Approved Java backend mapping to MySQL.");
        when(missingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Zebra");

        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            org.junit.jupiter.api.Assertions.assertTrue(prompt.contains("\"approvedRelationships\""));
            int alphaIndex = prompt.indexOf("\"skillName\":\"Alpha\"");
            int zebraIndex = prompt.indexOf("\"skillName\":\"Zebra\"");
            org.junit.jupiter.api.Assertions.assertTrue(alphaIndex >= 0);
            org.junit.jupiter.api.Assertions.assertTrue(zebraIndex > alphaIndex);
            return """
                    {"matches":[]}
                    """;
        });

        handler.execute(1L);

        verify(aiProvider).generateText(any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldFailWhenGeminiReturnsInvalidJson() {
        stubValidScenario("Developed REST APIs using Spring Boot for enterprise applications.");
        stubMissingSkillDetails();
        when(aiProvider.generateText(any())).thenReturn("not-json");

        assertThrows(IllegalStateException.class, () -> handler.execute(1L));

        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
    }

    @Test
    void shouldRejectInvalidAnalysisId() {
        assertThrows(IllegalArgumentException.class, () -> handler.execute(0L));
        verifyNoInteractions(analysisRepository, aiProvider);
    }
}
