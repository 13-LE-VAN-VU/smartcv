
package com.smartcv.skill.discovery;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.config.GroqProperties;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillDiscoveryOrchestratorTest {

    @Mock
    private AiProvider aiProvider;

    @Mock
    private GroqProperties groqProperties;

    @Mock
    private CvSnapshotRepository cvSnapshotRepository;

    @Mock
    private JdSnapshotRepository jdSnapshotRepository;

    @Mock
    private SkillDiscoveryService skillDiscoveryService;

    @Mock
    private CvSnapshot cvSnapshot;

    @Mock
    private JdSnapshot jdSnapshot;

    private SkillDiscoveryOrchestrator orchestrator;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String CV_TEXT =
            "Developed applications using Java and Docker.";

    private static final String JD_TEXT =
            "Docker is required for this position.";

    @BeforeEach
    void setUp() {
        orchestrator = new SkillDiscoveryOrchestrator(
                aiProvider,
                groqProperties,
                objectMapper,
                cvSnapshotRepository,
                jdSnapshotRepository,
                skillDiscoveryService
        );
    }

    private void mockValidSnapshots() {

        when(cvSnapshotRepository.findByAnalysis_Id(7L))
                .thenReturn(Optional.of(cvSnapshot));

        when(jdSnapshotRepository.findByAnalysis_Id(7L))
                .thenReturn(Optional.of(jdSnapshot));

        when(cvSnapshot.getExtractionStatus())
                .thenReturn(CvExtractionStatus.COMPLETED);

        when(cvSnapshot.getExtractedText())
                .thenReturn(CV_TEXT);

        when(jdSnapshot.getJdContent())
                .thenReturn(JD_TEXT);
    }

    @Test
    void shouldParseAiResponseAndPersistValidProposal() {

        mockValidSnapshots();

        String aiResponse = """
                {
                  "proposals": [
                    {
                      "skill_name": "Docker",
                      "suggested_type": "HARD",
                      "jd_evidence": "Docker is required",
                      "cv_evidence": "using Java and Docker",
                      "ai_explanation": "Docker is a containerization technology used to package applications."
                    }
                  ]
                }
                """;

        when(aiProvider.generateText(anyString()))
                .thenReturn(aiResponse);

        SkillDiscoveryPersistenceResult expectedResult =
                new SkillDiscoveryPersistenceResult(
                        1, 1, 0, 0, 0
                );

        when(skillDiscoveryService.persistProposals(
                eq(7L),
                eq(CV_TEXT),
                eq(JD_TEXT),
                anyList()
        )).thenReturn(expectedResult);

        SkillDiscoveryPersistenceResult actualResult =
                orchestrator.discover(7L);

        assertSame(expectedResult, actualResult);

        ArgumentCaptor<List<SkillDiscoveryProposal>> captor =
                ArgumentCaptor.forClass(List.class);

        verify(skillDiscoveryService).persistProposals(
                eq(7L),
                eq(CV_TEXT),
                eq(JD_TEXT),
                captor.capture()
        );

        List<SkillDiscoveryProposal> proposals =
                captor.getValue();

        assertEquals(1, proposals.size());
        assertEquals("Docker", proposals.get(0).skillName());
        assertEquals(
                SuggestedSkillType.HARD,
                proposals.get(0).suggestedType()
        );
        assertEquals(
                "Docker is required",
                proposals.get(0).jdEvidence()
        );
        assertEquals(
                "using Java and Docker",
                proposals.get(0).cvEvidence()
        );
        assertEquals(
                "Docker is a containerization technology used to package applications.",
                proposals.get(0).aiExplanation()
        );
    }

    @Test
    void shouldRejectInvalidJsonResponse() {

        mockValidSnapshots();

        when(aiProvider.generateText(anyString()))
                .thenReturn("This is not valid JSON");

        assertThrows(
                IllegalStateException.class,
                () -> orchestrator.discover(7L)
        );

        verify(skillDiscoveryService, never())
                .persistProposals(
                        anyLong(),
                        anyString(),
                        anyString(),
                        anyList()
                );
    }

    @Test
    void shouldRejectMissingCvSnapshot() {

        when(cvSnapshotRepository.findByAnalysis_Id(7L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> orchestrator.discover(7L)
        );

        verify(aiProvider, never()).generateText(anyString());
        verifyNoInteractions(skillDiscoveryService);
    }

    @Test
    void shouldRejectInvalidAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> orchestrator.discover(0L)
        );

        verifyNoInteractions(aiProvider);
    }
}
