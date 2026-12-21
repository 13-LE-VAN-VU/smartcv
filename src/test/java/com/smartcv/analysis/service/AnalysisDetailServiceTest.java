package com.smartcv.analysis.service;

import com.smartcv.analysis.dto.AnalysisDetailResponse;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.suggestion.AnalysisSuggestionRepository;
import com.smartcv.suggestion.SuggestionEvidenceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalysisDetailServiceTest {

    private static final Long ANALYSIS_ID = 1L;
    private static final Long USER_ID = 2L;

    @Mock private AnalysisRepository analysisRepository;
    @Mock private CvSnapshotRepository cvSnapshotRepository;
    @Mock private JdSnapshotRepository jdSnapshotRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private AtsResultRepository atsResultRepository;
    @Mock private AnalysisTaskRepository analysisTaskRepository;
    @Mock private AnalysisSuggestionRepository suggestionRepository;
    @Mock private SuggestionEvidenceRepository evidenceRepository;
    @Mock private Analysis analysis;
    @Mock private AnalysisSkill matchedSkill;
    @Mock private AnalysisTask semanticTask;
    @Mock private AnalysisTask contextTask;

    private AnalysisDetailService service;

    @BeforeEach
    void setUp() {
        service = new AnalysisDetailService(
                analysisRepository,
                cvSnapshotRepository,
                jdSnapshotRepository,
                analysisSkillRepository,
                atsResultRepository,
                analysisTaskRepository,
                suggestionRepository,
                evidenceRepository
        );

        when(analysisRepository.findByIdAndUser_Id(ANALYSIS_ID, USER_ID))
                .thenReturn(Optional.of(analysis));
        when(analysis.getStatus()).thenReturn(AnalysisStatus.RUNNING);

        when(analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(ANALYSIS_ID))
                .thenReturn(List.of(matchedSkill));
        when(matchedSkill.getId()).thenReturn(10L);
        when(matchedSkill.getSkillNameSnapshot()).thenReturn("Communication");
        when(matchedSkill.getContext()).thenReturn(SkillContext.UNKNOWN);
        when(matchedSkill.getMatchStatus()).thenReturn(SkillMatchStatus.MATCHED);

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(ANALYSIS_ID))
                .thenReturn(List.of(semanticTask, contextTask));
        when(semanticTask.getId()).thenReturn(19L);
        when(semanticTask.getTaskType())
                .thenReturn(AnalysisTaskType.SEMANTIC_MATCHING);
        when(semanticTask.getStatus()).thenReturn(AnalysisTaskStatus.COMPLETED);
        when(contextTask.getId()).thenReturn(20L);
        when(contextTask.getTaskType())
                .thenReturn(AnalysisTaskType.CONTEXT_CLASSIFICATION);
    }

    @Test
    void shouldNotWarnAboutUnknownContextWhileClassificationIsRunning() {
        when(contextTask.getStatus()).thenReturn(AnalysisTaskStatus.RUNNING);

        AnalysisDetailResponse response =
                service.getAnalysisDetail(ANALYSIS_ID, USER_ID);

        assertTrue(response.scores().warnings().isEmpty());
    }

    @Test
    void shouldWarnWhenSemanticMatchingFails() {
        when(semanticTask.getStatus()).thenReturn(AnalysisTaskStatus.FAILED);
        when(contextTask.getStatus()).thenReturn(AnalysisTaskStatus.COMPLETED);

        AnalysisDetailResponse response =
                service.getAnalysisDetail(ANALYSIS_ID, USER_ID);

        assertTrue(response.scores().warnings().stream()
                .anyMatch(warning -> warning.contains("Semantic Matching")));
    }

    @Test
    void shouldWarnAboutUnknownContextAfterClassificationFails() {
        when(contextTask.getStatus()).thenReturn(AnalysisTaskStatus.FAILED);

        AnalysisDetailResponse response =
                service.getAnalysisDetail(ANALYSIS_ID, USER_ID);

        assertEquals(1, response.scores().warnings().size());
        assertTrue(response.scores().warnings().get(0)
                .contains("Communication"));
    }
}
