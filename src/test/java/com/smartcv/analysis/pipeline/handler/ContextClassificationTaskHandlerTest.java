package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContextClassificationTaskHandlerTest {

    @Mock private AnalysisRepository analysisRepository;
    @Mock private CvSnapshotRepository cvSnapshotRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private AiProvider aiProvider;
    @Mock private Analysis analysis;
    @Mock private CvSnapshot cvSnapshot;
    @Mock private AnalysisSkill matchedSkill;
    @Mock private AnalysisSkill relatedSkill;
    @Mock private AnalysisSkill missingSkill;
    @Mock private Skill matchedDictionarySkill;
    @Mock private Skill relatedDictionarySkill;

    private ContextClassificationTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ContextClassificationTaskHandler(
                analysisRepository,
                cvSnapshotRepository,
                analysisSkillRepository,
                aiProvider,
                new ObjectMapper()
        );
    }

    private void stubValidScenario() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn(
                "Technical Skills: Java, Spring Boot. "
                        + "Projects: Built a REST API using Java and Spring Boot in a university project.");
        when(analysisSkillRepository.findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(relatedSkill, matchedSkill, missingSkill));

        when(matchedSkill.getSkill()).thenReturn(matchedDictionarySkill);
        when(matchedDictionarySkill.getId()).thenReturn(101L);
        when(matchedSkill.getSkillNameSnapshot()).thenReturn("Java");
        when(matchedSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);
        when(matchedSkill.getEvidenceText()).thenReturn("Built a REST API using Java");

        when(relatedSkill.getSkill()).thenReturn(relatedDictionarySkill);
        when(relatedDictionarySkill.getId()).thenReturn(102L);
        when(relatedSkill.getSkillNameSnapshot()).thenReturn("Spring Boot");
        when(relatedSkill.getMatchStatus()).thenReturn(SkillMatchStatus.RELATED);
        when(relatedSkill.getEvidenceText()).thenReturn(
                "Built a REST API using Java and Spring Boot in a university project.");
        when(relatedSkill.getRelatedSkillName()).thenReturn("Spring Boot");
        when(relatedSkill.getRelationReason()).thenReturn("The CV shows Spring Boot, which is related to the requested framework skill.");

        when(missingSkill.getSkillNameSnapshot()).thenReturn("Docker");
        when(missingSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MISSING);
        when(missingSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
    }

    @Test
    void shouldReturnCorrectTaskType() {
        assertEquals(AnalysisTaskType.CONTEXT_CLASSIFICATION, handler.getTaskType());
    }

    @Test
    void shouldClassifyMatchedAndRelatedSkillsButNotMissingSkills() {
        stubValidScenario();
        when(matchedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(relatedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(aiProvider.generateText(any())).thenReturn("""
                {
                  "classifications": [
                    {"skillId": 101, "context": "USED", "reason": "The evidence describes building an API using Java."},
                    {"skillId": 102, "context": "USED", "reason": "The evidence describes using Spring Boot in a project."}
                  ]
                }
                """);

        handler.execute(1L);

        verify(matchedSkill).updateContext(SkillContext.USED);
        verify(relatedSkill).updateContext(SkillContext.USED);
        verify(missingSkill, never()).updateContext(any());
        verify(analysisSkillRepository).saveAll(List.of(matchedSkill, relatedSkill));
        verify(aiProvider).generateText(contains("Spring Boot"));
    }


    @Test
    void shouldDowngradeCommunicationUsedWhenEvidenceHasNoCommunicationAction() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn(
                "Technical Skills: Communication, Java. Projects: Built a REST API using Java."
        );

        AnalysisSkill communication = mock(AnalysisSkill.class);
        Skill dictionarySkill = mock(Skill.class);
        when(dictionarySkill.getId()).thenReturn(201L);
        when(communication.getSkill()).thenReturn(dictionarySkill);
        when(communication.getSkillNameSnapshot()).thenReturn("Communication");
        when(communication.getSkillTypeSnapshot()).thenReturn(SkillType.SOFT);
        when(communication.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);
        when(communication.getEvidenceText()).thenReturn("Technical Skills: Communication");
        when(communication.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(analysisSkillRepository.findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(communication));

        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":201,"context":"USED","reason":"The CV describes building an API."}
                ]}
                """);

        handler.execute(1L);

        verify(communication).updateContext(SkillContext.MENTIONED);
    }

    @Test
    void shouldKeepCommunicationUsedWhenEvidenceShowsExplicitCommunicationAction() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn(
                "Projects: Presented the API design to teammates and communicated implementation decisions."
        );

        AnalysisSkill communication = mock(AnalysisSkill.class);
        Skill dictionarySkill = mock(Skill.class);
        when(dictionarySkill.getId()).thenReturn(202L);
        when(communication.getSkill()).thenReturn(dictionarySkill);
        when(communication.getSkillNameSnapshot()).thenReturn("Communication");
        when(communication.getSkillTypeSnapshot()).thenReturn(SkillType.SOFT);
        when(communication.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);
        when(communication.getEvidenceText()).thenReturn(
                "Presented the API design to teammates and communicated implementation decisions."
        );
        when(communication.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(analysisSkillRepository.findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(communication));

        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":202,"context":"USED","reason":"The candidate presented and communicated technical decisions."}
                ]}
                """);

        handler.execute(1L);

        verify(communication).updateContext(SkillContext.USED);
    }

    @Test
    void shouldPreferExplicitProjectUsageWhenPromptContainsSkillListAndUsageEvidence() {
        stubValidScenario();
        String completeEvidence = "Technical Skills: Java, Spring Boot. "
                + "Projects: Built a REST API using Java and Spring Boot in a university project.";
        when(matchedSkill.getEvidenceText()).thenReturn(completeEvidence);
        when(relatedSkill.getEvidenceText()).thenReturn(completeEvidence);
        when(matchedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(relatedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            org.junit.jupiter.api.Assertions.assertTrue(
                    prompt.contains("ưu tiên đánh giá câu mô tả hành động")
            );
            org.junit.jupiter.api.Assertions.assertTrue(
                    prompt.contains("không hạ xuống MENTIONED")
            );
            return """
                    {"classifications":[
                      {"skillId":101,"context":"USED","reason":"The evidence describes building a REST API using Java."},
                      {"skillId":102,"context":"USED","reason":"The evidence describes using Spring Boot in a university project."}
                    ]}
                    """;
        });

        handler.execute(1L);

        verify(matchedSkill).updateContext(SkillContext.USED);
        verify(relatedSkill).updateContext(SkillContext.USED);
    }

    @Test
    void shouldClassifyRelatedSkillAsMentionedWhenEvidenceOnlyListsIt() {
        stubValidScenario();
        when(relatedSkill.getEvidenceText()).thenReturn(
                "Technical Skills: Java, Spring Boot.");
        when(matchedSkill.getContext()).thenReturn(SkillContext.USED);
        when(relatedSkill.getContext()).thenReturn(SkillContext.USED);
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"The evidence describes building an API using Java."},
                  {"skillId":102,"context":"MENTIONED","reason":"The evidence only mentions Spring Boot without describing its use."}
                ]}
                """);

        handler.execute(1L);

        verify(relatedSkill).updateContext(SkillContext.MENTIONED);
    }

    @Test
    void shouldClassifyRelatedSkillAsLearningWhenEvidenceDescribesLearning() {
        stubValidScenario();
        when(cvSnapshot.getExtractedText()).thenReturn(
                "Technical Skills: Java, Spring Boot. "
                        + "Projects: Built a REST API using Java and Spring Boot in a university project. "
                        + "Learning Spring Boot through online courses.");
        when(relatedSkill.getEvidenceText()).thenReturn(
                "Learning Spring Boot through online courses.");
        when(matchedSkill.getContext()).thenReturn(SkillContext.USED);
        when(relatedSkill.getContext()).thenReturn(SkillContext.USED);
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"The evidence describes building an API using Java."},
                  {"skillId":102,"context":"LEARNING","reason":"The evidence explicitly says the candidate is learning Spring Boot."}
                ]}
                """);

        handler.execute(1L);

        verify(relatedSkill).updateContext(SkillContext.LEARNING);
    }

    @Test
    void shouldKeepRelatedSkillUnknownWhenEvidenceDoesNotShowUsage() {
        stubValidScenario();
        when(cvSnapshot.getExtractedText()).thenReturn(
                "Technical Skills: Java, Spring Boot. "
                        + "Projects: Built a REST API using Java and Spring Boot in a university project. "
                        + "Spring Boot is listed as a preferred technology.");
        when(relatedSkill.getEvidenceText()).thenReturn(
                "Spring Boot is listed as a preferred technology.");
        when(matchedSkill.getContext()).thenReturn(SkillContext.USED);
        when(relatedSkill.getContext()).thenReturn(SkillContext.USED);
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"The evidence describes building an API using Java."},
                  {"skillId":102,"context":"UNKNOWN","reason":"The evidence does not provide enough detail to determine usage."}
                ]}
                """);

        handler.execute(1L);

        verify(relatedSkill).updateContext(SkillContext.UNKNOWN);
    }

    @Test
    void shouldGiveAiTheSemanticRelationReasonForRelatedSkill() {
        stubValidScenario();
        when(matchedSkill.getContext()).thenReturn(SkillContext.USED);
        when(relatedSkill.getContext()).thenReturn(SkillContext.USED);
        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            int javaIndex = prompt.indexOf("\"skillId\":101");
            int springBootIndex = prompt.indexOf("\"skillId\":102");
            org.junit.jupiter.api.Assertions.assertTrue(javaIndex >= 0);
            org.junit.jupiter.api.Assertions.assertTrue(springBootIndex > javaIndex);
            org.junit.jupiter.api.Assertions.assertFalse(prompt.contains("analysisSkillId"));
            org.junit.jupiter.api.Assertions.assertTrue(prompt.contains("The CV shows Spring Boot"));
            org.junit.jupiter.api.Assertions.assertTrue(prompt.contains("không mặc định RELATED là USED"));
            return """
                    {"classifications":[
                      {"skillId":101,"context":"USED","reason":"The evidence describes building an API using Java."},
                      {"skillId":102,"context":"USED","reason":"The evidence describes using Spring Boot in a project."}
                    ]}
                    """;
        });

        handler.execute(1L);
    }

    @Test
    void shouldKeepMissingSkillUnknownEvenWhenItHasPreviousContext() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn("Some CV text.");
        when(analysisSkillRepository.findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(missingSkill));
        when(missingSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MISSING);
        when(missingSkill.getContext()).thenReturn(SkillContext.USED);

        handler.execute(1L);

        verify(missingSkill).updateContext(SkillContext.UNKNOWN);
        verify(analysisSkillRepository).saveAll(List.of(missingSkill));
        verifyNoInteractions(aiProvider);
    }

    @Test
    void shouldNotCallAiWhenEvidenceIsNotPresentInCvSnapshot() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn("CV does not contain this evidence.");
        when(analysisSkillRepository.findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(matchedSkill));
        when(matchedSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);
        when(matchedSkill.getEvidenceText()).thenReturn("Evidence absent from source CV");
        when(matchedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);

        handler.execute(1L);

        verifyNoInteractions(aiProvider);
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldRejectAiProposalForSkillOutsideCurrentAnalysis() {
        stubValidScenario();
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"The evidence describes using Java."},
                  {"skillId":102,"context":"USED","reason":"The evidence describes using Spring Boot."},
                  {"skillId":999,"context":"USED","reason":"This ID is not part of this analysis."}
                ]}
                """);

        assertThrows(IllegalStateException.class, () -> handler.execute(1L));

        verify(matchedSkill, never()).updateContext(any());
        verify(relatedSkill, never()).updateContext(any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldFailWhenAiReturnsDuplicateSkillIds() {
        stubValidScenario();
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"First classification for Java."},
                  {"skillId":101,"context":"MENTIONED","reason":"Duplicate classification for Java."},
                  {"skillId":102,"context":"USED","reason":"The evidence describes using Spring Boot."}
                ]}
                """);

        assertThrows(IllegalStateException.class, () -> handler.execute(1L));
        verify(matchedSkill, never()).updateContext(any());
        verify(relatedSkill, never()).updateContext(any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldFailWhenAiReturnsOnlyPartialClassifications() {
        stubValidScenario();
        when(aiProvider.generateText(any())).thenReturn("""
                {"classifications":[
                  {"skillId":101,"context":"USED","reason":"The evidence describes using Java."}
                ]}
                """);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> handler.execute(1L)
        );

        org.junit.jupiter.api.Assertions.assertTrue(
                exception.getMessage().contains("102")
        );
        verify(matchedSkill, never()).updateContext(any());
        verify(relatedSkill, never()).updateContext(any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldFailWhenGeminiReturnsInvalidJson() {
        stubValidScenario();
        when(aiProvider.generateText(any())).thenReturn("not-json");

        assertThrows(IllegalStateException.class, () -> handler.execute(1L));

        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldRejectInvalidAnalysisId() {
        assertThrows(IllegalArgumentException.class, () -> handler.execute(0L));
        verifyNoInteractions(analysisRepository, cvSnapshotRepository, aiProvider);
    }
}
