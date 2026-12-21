package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.*;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.*;
import com.smartcv.persistence.repository.analysis.*;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemanticMatchingTaskHandlerTest {

    @Mock private AnalysisRepository analysisRepository;
    @Mock private CvSnapshotRepository cvSnapshotRepository;
    @Mock private JdSnapshotRepository jdSnapshotRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private SkillSynonymRepository skillSynonymRepository;
    @Mock private AiProvider aiProvider;
    @Mock private Analysis analysis;
    @Mock private CvSnapshot cvSnapshot;
    @Mock private JdSnapshot jdSnapshot;
    @Mock private AnalysisSkill missingAnalysisSkill;
    @Mock private Skill missingSkill;
    @Mock private Skill relatedSkill;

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
                aiProvider,
                new ObjectMapper()
        );
    }

    private void stubScenario(String cvText) {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(jdSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(jdSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText()).thenReturn(cvText);
        when(jdSnapshot.getJdContent()).thenReturn("Required skill: Java.");

        when(missingSkill.getId()).thenReturn(10L);
        when(missingSkill.getName()).thenReturn("Java");
        when(missingSkill.getType()).thenReturn(SkillType.HARD);
        when(relatedSkill.getId()).thenReturn(20L);
        when(relatedSkill.getName()).thenReturn("Spring Boot");
        when(relatedSkill.getType()).thenReturn(SkillType.HARD);

        when(missingAnalysisSkill.getSkill()).thenReturn(missingSkill);
        when(missingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Java");
        when(missingAnalysisSkill.getSkillTypeSnapshot()).thenReturn(SkillType.HARD);
        when(missingAnalysisSkill.getRequirement()).thenReturn(SkillRequirement.REQUIRED);

        lenient().when(analysisSkillRepository.findAllByAnalysis_IdAndMatchStatus(
                1L, SkillMatchStatus.MISSING)).thenReturn(List.of(missingAnalysisSkill));
        lenient().when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(missingSkill, relatedSkill));
        when(skillSynonymRepository.findAll()).thenReturn(List.of());
    }

    /**
     * Thiết lập dữ liệu tối thiểu cho trường hợp CV không có kỹ năng
     * nào trong danh mục được nhận diện. Không stub các entity kỹ năng
     * hoặc requirement vì handler trả về trước khi cần sử dụng chúng.
     */
    private void stubScenarioWithoutCvEvidence() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(jdSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(jdSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText())
                .thenReturn("Worked on documentation and project coordination.");
        when(jdSnapshot.getJdContent()).thenReturn("Required skill: Java.");

        when(missingAnalysisSkill.getSkillNameSnapshot()).thenReturn("Java");
        when(missingAnalysisSkill.getSkillTypeSnapshot()).thenReturn(SkillType.HARD);
        when(analysisSkillRepository.findAllByAnalysis_IdAndMatchStatus(
                1L, SkillMatchStatus.MISSING))
                .thenReturn(List.of(missingAnalysisSkill));
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of());
        when(skillSynonymRepository.findAll()).thenReturn(List.of());
    }

    private String proposal(long missingId, long relatedId, String reason) {
        return """
                {"matches":[{"missingSkillId":%d,"relatedSkillId":%d,"relationReason":"%s"}]}
                """.formatted(missingId, relatedId, reason);
    }

    @Test
    void shouldEvaluateSemanticRelevanceWithoutApprovedRelationshipCatalog() {
        stubScenario("Built REST APIs and production services using Spring Boot.");
        when(aiProvider.generateText(any())).thenReturn(proposal(
                10, 20, "Spring Boot is a Java application framework; CV evidence shows practical use."
        ));

        handler.execute(1L);

        verify(aiProvider).generateText(argThat(prompt ->
                prompt.contains("missingSkills:")
                        && prompt.contains("cvSkills:")
                        && prompt.contains("Spring Boot")
                        && !prompt.contains("approvedRelationships")));
        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"),
                contains("Java application framework"),
                contains("Spring Boot"),
                eq("CV")
        );
        verify(analysisSkillRepository).saveAll(List.of(missingAnalysisSkill));
    }

    @Test
    void shouldPreferProjectEvidenceOverEarlierTechnicalSkillsMention() {
        stubScenario("""
                Technical Skills:
                Spring Boot
                Projects:
                Built and deployed a REST API using Spring Boot to implement authentication.
                """);
        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            assertTrue(prompt.contains(
                    "Built and deployed a REST API using Spring Boot to implement authentication."
            ));
            return proposal(
                    10,
                    20,
                    "Spring Boot is a Java application framework used in the project."
            );
        });

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"),
                contains("Java application framework"),
                contains("Built and deployed"),
                eq("CV")
        );
    }

    @Test
    void shouldPreferProjectSentenceWhenCvExtractionHasNoLineBreaks() {
        stubScenario(
                "Technical Skills: Spring Boot. "
                        + "Projects: Built and deployed a REST API using Spring Boot."
        );
        when(aiProvider.generateText(any())).thenAnswer(invocation -> {
            String prompt = invocation.getArgument(0);
            assertTrue(prompt.contains(
                    "Projects: Built and deployed a REST API using Spring Boot."
            ));
            return proposal(
                    10,
                    20,
                    "Spring Boot is a Java application framework used in the project."
            );
        });

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"),
                contains("Java application framework"),
                contains("Built and deployed"),
                eq("CV")
        );
    }

    @Test
    void shouldRecognizeHyphenatedSkillAliasInSemanticEvidence() {
        stubScenario("Built REST APIs using Spring-Boot for backend services.");
        when(aiProvider.generateText(any())).thenReturn(proposal(
                10,
                20,
                "Spring Boot is used as a backend framework."
        ));

        handler.execute(1L);

        verify(aiProvider).generateText(argThat(prompt ->
                prompt.contains("Built REST APIs using Spring-Boot")
        ));
        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"),
                contains("backend framework"),
                contains("Spring-Boot"),
                eq("CV")
        );
    }

    @Test
    void shouldIgnoreCandidateIdOutsideVerifiedCvSkillList() {
        stubScenario("Built REST APIs using Spring Boot and worked with SQL.");
        when(aiProvider.generateText(any())).thenReturn(proposal(
                10, 999, "This candidate does not exist in the supplied CV skill list."
        ));

        handler.execute(1L);

        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldNotCallAiWhenNoCatalogSkillHasCvEvidence() {
        stubScenarioWithoutCvEvidence();

        handler.execute(1L);

        verifyNoInteractions(aiProvider);
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldNotInferDockerFromGitMavenOrBackendFrameworks() {
        when(analysisRepository.findById(1L)).thenReturn(Optional.of(analysis));
        when(cvSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(cvSnapshot));
        when(jdSnapshotRepository.findByAnalysis_Id(1L)).thenReturn(Optional.of(jdSnapshot));
        when(cvSnapshot.getExtractionStatus()).thenReturn(CvExtractionStatus.COMPLETED);
        when(cvSnapshot.getExtractedText())
                .thenReturn("Used Git, GitHub and Maven to build backend services with Spring Boot.");
        when(jdSnapshot.getJdContent()).thenReturn("Preferred qualifications: Docker.");

        AnalysisSkill missingDocker = mock(AnalysisSkill.class);
        when(missingDocker.getSkillNameSnapshot()).thenReturn("Docker");
        when(missingDocker.getSkillTypeSnapshot()).thenReturn(SkillType.HARD);
        when(analysisSkillRepository.findAllByAnalysis_IdAndMatchStatus(
                1L, SkillMatchStatus.MISSING))
                .thenReturn(List.of(missingDocker));

        handler.execute(1L);

        verifyNoInteractions(aiProvider);
        verify(missingDocker, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldAllowOneCvSkillToSupportOtherMissingSkillsButKeepDockerUnmatched() {
        stubScenario("Used Java and Spring Boot to build backend services.");

        AnalysisSkill missingDocker = mock(AnalysisSkill.class);
        when(missingDocker.getSkillNameSnapshot()).thenReturn("Docker");
        when(missingDocker.getSkillTypeSnapshot()).thenReturn(SkillType.HARD);

        when(analysisSkillRepository.findAllByAnalysis_IdAndMatchStatus(
                1L, SkillMatchStatus.MISSING))
                .thenReturn(List.of(missingAnalysisSkill, missingDocker));
        when(aiProvider.generateText(any())).thenReturn("""
                {"matches":[
                  {"missingSkillId":10,"relatedSkillId":20,"relationReason":"Spring Boot is a Java framework."},
                  {"missingSkillId":11,"relatedSkillId":20,"relationReason":"Spring Boot applications can be packaged and deployed in Docker."}
                ]}
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill).updateSemanticMatchResult(
                eq("Spring Boot"), contains("Java framework"), contains("Spring Boot"), eq("CV"));
        verify(missingDocker, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository).saveAll(List.of(missingAnalysisSkill));
    }

    @Test
    void shouldRejectMultipleCandidatesForTheSameMissingSkillAsAmbiguous() {
        stubScenario("Used Spring Boot and Docker in production projects.");
        when(relatedSkill.getName()).thenReturn("Spring Boot");
        Skill docker = mock(Skill.class);
        when(docker.getId()).thenReturn(30L);
        when(docker.getName()).thenReturn("Docker");
        when(docker.getType()).thenReturn(SkillType.HARD);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(missingSkill, relatedSkill, docker));
        when(aiProvider.generateText(any())).thenReturn("""
                {"matches":[
                  {"missingSkillId":10,"relatedSkillId":20,"relationReason":"Spring Boot is built on Java."},
                  {"missingSkillId":10,"relatedSkillId":30,"relationReason":"Docker can host Java services."}
                ]}
                """);

        handler.execute(1L);

        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldRejectSelfMatchingProposal() {
        stubScenario("Used Java and Spring Boot extensively in backend projects.");
        when(aiProvider.generateText(any())).thenReturn(proposal(
                10, 10, "A skill must not be related to itself."
        ));

        handler.execute(1L);

        verify(missingAnalysisSkill, never())
                .updateSemanticMatchResult(any(), any(), any(), any());
        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldFailWhenAiReturnsInvalidJson() {
        stubScenario("Built REST APIs using Spring Boot.");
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
