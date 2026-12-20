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
    @Mock private Skill secondMissingSkill;
    @Mock private SkillRelationship secondApprovedRelationship;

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

        when(relatedSkill.getId()).thenReturn(20L);
        when(relatedSkill.getName()).thenReturn("Spring Boot");
        when(relatedSkill.getType()).thenReturn(SkillType.HARD);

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

    private void stubActiveSkill(Skill skill) {
        when(skill.getStatus()).thenReturn(SkillStatus.ACTIVE);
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
        stubActiveSkill(missingSkill);
        stubActiveSkill(relatedSkill);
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
    void shouldAllowOneCvSkillToSupportMultipleMissingJdSkills() {
        when(alsoMissingAnalysisSkill.getSkillTypeSnapshot())
                .thenReturn(SkillType.HARD);
        when(alsoMissingAnalysisSkill.getSkill()).thenReturn(secondMissingSkill);
        when(alsoMissingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Docker");
        when(alsoMissingAnalysisSkill.getRequirement())
                .thenReturn(SkillRequirement.REQUIRED);

        when(secondMissingSkill.getId()).thenReturn(11L);
        when(secondMissingSkill.getName()).thenReturn("Docker");
        when(secondMissingSkill.getType()).thenReturn(SkillType.HARD);
        when(secondMissingSkill.getStatus()).thenReturn(SkillStatus.ACTIVE);

        stubValidScenario(
                "Developed Java applications using Spring Boot.",
                List.of(missingAnalysisSkill, alsoMissingAnalysisSkill),
                List.of(missingSkill, secondMissingSkill, relatedSkill)
        );
        stubActiveSkill(missingSkill);
        stubActiveSkill(relatedSkill);
        stubMissingSkillDetails();

        when(secondApprovedRelationship.getRequiredSkill()).thenReturn(secondMissingSkill);
        when(secondApprovedRelationship.getCandidateSkill()).thenReturn(relatedSkill);
        when(secondApprovedRelationship.getRelationshipType()).thenReturn("RELATED_TO");
        when(secondApprovedRelationship.getRationale())
                .thenReturn("Spring Boot is built on the Java ecosystem.");
        when(secondApprovedRelationship.getPriority()).thenReturn((short) 1);
        when(skillRelationshipRepository
                .findAllByRequiredSkill_IdInAndCandidateSkill_IdInAndStatusOrderByPriorityAscIdAsc(
                        org.mockito.ArgumentMatchers.anyCollection(),
                        org.mockito.ArgumentMatchers.anyCollection(),
                        eq(SkillRelationshipStatus.ACTIVE)
                )).thenReturn(List.of(approvedRelationship, secondApprovedRelationship));

        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "matches": [
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 20,
                      "relationReason": "Java is related to Spring Boot."
                    },
                    {
                      "missingSkillId": 11,
                      "relatedSkillId": 20,
                      "relationReason": "Docker is related to Spring Boot."
                    }
                  ]
                }
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"), contains("Verified catalog rationale"),
                contains("Spring Boot"), eq("CV")
        );
        verify(alsoMissingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"), contains("Spring Boot is built on the Java ecosystem"),
                contains("Spring Boot"), eq("CV")
        );
        verify(analysisSkillRepository).saveAll(
                List.of(missingAnalysisSkill, alsoMissingAnalysisSkill)
        );
    }

    @Test
    void shouldChooseHighestPriorityCandidateWhenOneJdSkillHasMultipleProposals() {
        when(eligibleCvSkill.getId()).thenReturn(30L);
        when(eligibleCvSkill.getName()).thenReturn("Docker");
        when(eligibleCvSkill.getType()).thenReturn(SkillType.HARD);
        when(eligibleCvSkill.getStatus()).thenReturn(SkillStatus.ACTIVE);

        stubValidScenario(
                "Developed Java applications using Spring Boot and Docker.",
                List.of(missingAnalysisSkill),
                List.of(missingSkill, relatedSkill, eligibleCvSkill)
        );
        stubActiveSkill(missingSkill);
        stubActiveSkill(relatedSkill);
        stubMissingSkillDetails();

        // Spring Boot được đề xuất trước nhưng có priority thấp hơn Docker.
        when(approvedRelationship.getPriority()).thenReturn((short) 5);
        when(secondApprovedRelationship.getRequiredSkill()).thenReturn(missingSkill);
        when(secondApprovedRelationship.getCandidateSkill()).thenReturn(eligibleCvSkill);
        when(secondApprovedRelationship.getRelationshipType()).thenReturn("RELATED_TO");
        when(secondApprovedRelationship.getRationale())
                .thenReturn("Docker is an approved supporting skill for the JD requirement.");
        when(secondApprovedRelationship.getPriority()).thenReturn((short) 1);
        when(skillRelationshipRepository
                .findAllByRequiredSkill_IdInAndCandidateSkill_IdInAndStatusOrderByPriorityAscIdAsc(
                        org.mockito.ArgumentMatchers.anyCollection(),
                        org.mockito.ArgumentMatchers.anyCollection(),
                        eq(SkillRelationshipStatus.ACTIVE)
                )).thenReturn(List.of(approvedRelationship, secondApprovedRelationship));

        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "matches": [
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 20,
                      "relationReason": "Spring Boot is related to Java."
                    },
                    {
                      "missingSkillId": 10,
                      "relatedSkillId": 30,
                      "relationReason": "Docker supports application deployment."
                    }
                  ]
                }
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Docker"),
                contains("Docker is an approved supporting skill"),
                contains("Docker"),
                eq("CV")
        );
        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(eq("Spring Boot"), any(), any(), any());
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
        stubActiveSkill(missingSkill);
        stubActiveSkill(relatedSkill);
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

        // MySQL xuất hiện trong CV nhưng không có cặp quan hệ được Admin duyệt
        // với kỹ năng JD đang thiếu, nên không được dùng làm relatedSkill.
        stubValidScenario(
                "Developed REST APIs using Spring Boot and MySQL for enterprise applications.",
                List.of(missingAnalysisSkill, alsoMissingAnalysisSkill),
                List.of(missingSkill, relatedSkill, eligibleCvSkill)
        );
        stubMissingSkillDetails();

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
        stubActiveSkill(missingSkill);
        stubMissingSkillDetails();
        when(approvedRelationship.getCandidateSkill()).thenReturn(eligibleCvSkill);
        when(approvedRelationship.getRationale()).thenReturn("Approved Java backend mapping to MySQL.");
        when(missingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Zebra");

        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            org.junit.jupiter.api.Assertions.assertTrue(prompt.contains("approvedRelationships:"));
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
        stubActiveSkill(missingSkill);
        stubActiveSkill(relatedSkill);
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
