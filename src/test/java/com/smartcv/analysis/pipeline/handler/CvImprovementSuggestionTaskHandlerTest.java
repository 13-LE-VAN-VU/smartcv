
package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.suggestion.EvidenceSource;
import com.smartcv.persistence.entity.suggestion.SuggestionPriority;
import com.smartcv.persistence.entity.suggestion.SuggestionType;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.suggestion.CvImprovementSuggestionPersistenceService;
import com.smartcv.suggestion.CvImprovementSuggestionPersistenceService.SuggestionCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CvImprovementSuggestionTaskHandlerTest {

    @Mock private CvSnapshotRepository cvSnapshotRepository;
    @Mock private JdSnapshotRepository jdSnapshotRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private AtsResultRepository atsResultRepository;
    @Mock private CvImprovementSuggestionPersistenceService persistenceService;
    @Mock private AiProvider aiProvider;
    @Mock private CvSnapshot cvSnapshot;
    @Mock private JdSnapshot jdSnapshot;
    @Mock private AnalysisSkill missingSkill;
    @Mock private AnalysisSkill matchedSkill;

    private CvImprovementSuggestionTaskHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CvImprovementSuggestionTaskHandler(
                cvSnapshotRepository,
                jdSnapshotRepository,
                analysisSkillRepository,
                atsResultRepository,
                persistenceService,
                aiProvider,
                new ObjectMapper()
        );
    }

    private void stubBase(List<AnalysisSkill> skills) {
        when(cvSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(cvSnapshot));

        when(jdSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(jdSnapshot));

        when(cvSnapshot.getExtractionStatus())
                .thenReturn(CvExtractionStatus.COMPLETED);

        when(cvSnapshot.getExtractedText()).thenReturn(
                "Built a REST API using Java and Spring Boot in a university project."
        );

        when(jdSnapshot.getJdContent()).thenReturn(
                "Required skills: Java, Spring Boot and SQL."
        );

        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(skills);

        when(atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(1L))
                .thenReturn(List.<AtsResult>of());
    }

    private void stubMissingSkill() {
        when(missingSkill.getId()).thenReturn(101L);
        when(missingSkill.getSkillNameSnapshot()).thenReturn("Spring Boot");
        when(missingSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MISSING);
        when(missingSkill.getRequirement()).thenReturn(SkillRequirement.REQUIRED);
        when(missingSkill.getSkillTypeSnapshot()).thenReturn(null);
        when(missingSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(missingSkill.getRelatedSkillName()).thenReturn(null);
        when(missingSkill.getEvidenceText()).thenReturn(null);
    }

    private void stubMatchedSkill() {
        when(matchedSkill.getId()).thenReturn(202L);
        when(matchedSkill.getSkillNameSnapshot()).thenReturn("Spring Boot");
        when(matchedSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);
    }

    @Test
    void shouldReturnCorrectTaskType() {
        assertEquals(
                AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION,
                handler.getTaskType()
        );
    }

    @Test
    void shouldSaveJavaSkillGapBeforeCallingAi() {
        stubMissingSkill();
        stubBase(List.of(missingSkill));

        when(aiProvider.generateText(any()))
                .thenReturn("{\"suggestions\":[]}");

        handler.execute(1L);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<SuggestionCommand>> captor =
                (ArgumentCaptor) ArgumentCaptor.forClass(List.class);

        var order = inOrder(persistenceService, aiProvider);

        order.verify(persistenceService).saveJavaSuggestions(
                org.mockito.ArgumentMatchers.eq(1L),
                captor.capture()
        );

        SuggestionCommand command = captor.getValue().get(0);

        assertEquals(101L, command.analysisSkillId());
        assertEquals(SuggestionType.SKILL_GAP, command.suggestionType());
        assertEquals(SuggestionPriority.HIGH, command.priority());
        assertEquals(EvidenceSource.JD, command.evidenceSource());
        assertTrue(command.evidenceText().contains("Spring Boot"));

        order.verify(aiProvider).generateText(contains("Spring Boot"));
    }

    @Test
    void shouldPersistOnlyAiSuggestionWithVerifiedEvidence() {
        stubBase(List.of());

        when(aiProvider.generateText(any())).thenReturn("""
                {"suggestions":[
                  {
                    "suggestionType":"CV_CONTENT",
                    "content":"Nêu rõ vai trò cá nhân trong dự án REST API.",
                    "priority":"MEDIUM",
                    "analysisSkillId":null,
                    "evidenceSource":"CV",
                    "evidenceText":"Built a REST API using Java"
                  }
                ]}
                """);

        handler.execute(1L);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<SuggestionCommand>> captor =
                (ArgumentCaptor) ArgumentCaptor.forClass(List.class);

        verify(persistenceService).saveAiSuggestions(
                org.mockito.ArgumentMatchers.eq(1L),
                captor.capture()
        );

        assertEquals(1, captor.getValue().size());
        assertEquals(
                SuggestionType.CV_CONTENT,
                captor.getValue().get(0).suggestionType()
        );
        assertEquals(
                EvidenceSource.CV,
                captor.getValue().get(0).evidenceSource()
        );
        assertTrue(captor.getValue().get(0).evidenceText()
                .contains("Built a REST API using Java"));
    }

    @Test
    void shouldRejectSuggestionToAddSkillAlreadyMatched() {
        stubMatchedSkill();
        stubBase(List.of(matchedSkill));

        when(aiProvider.generateText(any())).thenReturn("""
                {"suggestions":[
                  {
                    "suggestionType":"CV_CONTENT",
                    "content":"Thêm Spring Boot vào mục Technical Skills.",
                    "priority":"MEDIUM",
                    "analysisSkillId":202,
                    "evidenceSource":"CV",
                    "evidenceText":"Spring Boot"
                  }
                ]}
                """);

        handler.execute(1L);

        verify(persistenceService, never())
                .saveAiSuggestions(any(), anyList());
    }

    @Test
    void shouldKeepSuggestionThatClarifiesEvidenceForMatchedSkill() {
        stubMatchedSkill();
        stubBase(List.of(matchedSkill));

        when(aiProvider.generateText(any())).thenReturn("""
                {"suggestions":[
                  {
                    "suggestionType":"CV_CONTENT",
                    "content":"Nêu rõ vai trò cá nhân khi sử dụng Spring Boot trong dự án.",
                    "priority":"MEDIUM",
                    "analysisSkillId":202,
                    "evidenceSource":"CV",
                    "evidenceText":"Built a REST API using Java and Spring Boot"
                  }
                ]}
                """);

        handler.execute(1L);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<SuggestionCommand>> captor =
                (ArgumentCaptor) ArgumentCaptor.forClass(List.class);

        verify(persistenceService).saveAiSuggestions(
                org.mockito.ArgumentMatchers.eq(1L),
                captor.capture()
        );

        assertEquals(1, captor.getValue().size());
        assertEquals(
                "Nêu rõ vai trò cá nhân khi sử dụng Spring Boot trong dự án.",
                captor.getValue().get(0).content()
        );
    }

    @Test
    void shouldRejectAiSuggestionWhenEvidenceIsNotInSnapshot() {
        stubBase(List.of());

        when(aiProvider.generateText(any())).thenReturn("""
                {"suggestions":[
                  {
                    "suggestionType":"CV_FORMAT",
                    "content":"Thêm phần chứng chỉ quốc tế.",
                    "priority":"LOW",
                    "analysisSkillId":null,
                    "evidenceSource":"CV",
                    "evidenceText":"Certified Kubernetes Administrator"
                  }
                ]}
                """);

        handler.execute(1L);

        verify(persistenceService, never())
                .saveAiSuggestions(any(), anyList());
    }

    @Test
    void shouldRejectAiSkillGapBecauseJavaOwnsThatSuggestionType() {
        stubBase(List.of());

        when(aiProvider.generateText(any())).thenReturn("""
                {"suggestions":[
                  {
                    "suggestionType":"SKILL_GAP",
                    "content":"Thêm Kubernetes vào CV.",
                    "priority":"HIGH",
                    "analysisSkillId":null,
                    "evidenceSource":"JD",
                    "evidenceText":"Required skills: Java"
                  }
                ]}
                """);

        handler.execute(1L);

        verify(persistenceService, never())
                .saveAiSuggestions(any(), anyList());
    }

    @Test
    void shouldSkipAiWhenProviderThrowsAndKeepJavaPhaseSuccessful() {
        stubMissingSkill();
        stubBase(List.of(missingSkill));

        when(aiProvider.generateText(any()))
                .thenThrow(new IllegalStateException("Groq timeout"));

        handler.execute(1L);

        verify(persistenceService)
                .saveJavaSuggestions(org.mockito.ArgumentMatchers.eq(1L), anyList());

        verify(persistenceService, never())
                .saveAiSuggestions(any(), anyList());
    }

    @Test
    void shouldSkipAiWhenResponseIsInvalidJson() {
        stubBase(List.of());

        when(aiProvider.generateText(any())).thenReturn("not-json");

        handler.execute(1L);

        verify(persistenceService)
                .saveJavaSuggestions(org.mockito.ArgumentMatchers.eq(1L), anyList());

        verify(persistenceService, never())
                .saveAiSuggestions(any(), anyList());
    }


    @Test
    void shouldPropagateDatabaseErrorWhenPersistingAiSuggestions() {
        stubBase(List.of());

        when(aiProvider.generateText(any())).thenReturn("""
            {"suggestions":[
              {
                "suggestionType":"CV_FORMAT",
                "content":"Sử dụng tiêu đề mục rõ ràng.",
                "priority":"MEDIUM",
                "analysisSkillId":null,
                "evidenceSource":"CV",
                "evidenceText":"Built a REST API using Java"
              }
            ]}
            """);

        when(persistenceService.saveAiSuggestions(
                org.mockito.ArgumentMatchers.eq(1L),
                anyList()
        )).thenThrow(new IllegalStateException("Database unavailable"));

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(1L)
        );
    }




    @Test
    void shouldNotCreateJavaSkillGapWhenSkillNameIsNotInJdSnapshot() {
        stubMissingSkill();
        stubBase(List.of(missingSkill));

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java and SQL.");

        when(aiProvider.generateText(any()))
                .thenReturn("{\"suggestions\":[]}");

        handler.execute(1L);

        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<SuggestionCommand>> captor =
                (ArgumentCaptor) ArgumentCaptor.forClass(List.class);

        verify(persistenceService).saveJavaSuggestions(
                org.mockito.ArgumentMatchers.eq(1L),
                captor.capture()
        );

        assertTrue(captor.getValue().isEmpty());
    }

    @Test
    void shouldRejectInvalidAnalysisIdWithoutAccessingDependencies() {
        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(0L)
        );

        verifyNoInteractions(
                cvSnapshotRepository,
                jdSnapshotRepository,
                analysisSkillRepository,
                atsResultRepository,
                persistenceService,
                aiProvider
        );
    }
}
