
package com.smartcv.suggestion;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.suggestion.AnalysisSuggestion;
import com.smartcv.persistence.entity.suggestion.EvidenceSource;
import com.smartcv.persistence.entity.suggestion.SuggestionEvidence;
import com.smartcv.persistence.entity.suggestion.SuggestionPriority;
import com.smartcv.persistence.entity.suggestion.SuggestionSource;
import com.smartcv.persistence.entity.suggestion.SuggestionType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CvImprovementSuggestionPersistenceServiceTest {

    @Mock private AnalysisRepository analysisRepository;
    @Mock private AnalysisSkillRepository analysisSkillRepository;
    @Mock private AnalysisSuggestionRepository suggestionRepository;
    @Mock private SuggestionEvidenceRepository evidenceRepository;
    @Mock private Analysis analysis;
    @Mock private AnalysisSkill missingSkill;

    private CvImprovementSuggestionPersistenceService service;


    @BeforeEach
    void setUp() {
        service = new CvImprovementSuggestionPersistenceService(
                analysisRepository,
                analysisSkillRepository,
                suggestionRepository,
                evidenceRepository
        );

        lenient().when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));

        lenient().when(analysis.getId()).thenReturn(1L);

        lenient().when(analysisSkillRepository
                        .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(1L))
                .thenReturn(List.of(missingSkill));

        lenient().when(missingSkill.getId()).thenReturn(101L);

        lenient().when(missingSkill.getAnalysis()).thenReturn(analysis);

        lenient().when(missingSkill.getMatchStatus())
                .thenReturn(SkillMatchStatus.MISSING);

        lenient().when(suggestionRepository
                        .findAllByAnalysis_IdOrderByCreatedAtDescIdDesc(1L))
                .thenReturn(List.of());

        lenient().when(suggestionRepository.save(any(AnalysisSuggestion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        lenient().when(evidenceRepository.save(any(SuggestionEvidence.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }


    @Test
    void shouldPersistJavaSkillGapAndEvidence() {
        var command = new CvImprovementSuggestionPersistenceService.SuggestionCommand(
                101L,
                SuggestionType.SKILL_GAP,
                SuggestionPriority.HIGH,
                "Bổ sung Spring Boot nếu có kinh nghiệm thực tế.",
                EvidenceSource.JD,
                "Required skills: Spring Boot"
        );

        assertEquals(
                1,
                service.saveJavaSuggestions(1L, List.of(command))
        );

        ArgumentCaptor<AnalysisSuggestion> suggestionCaptor =
                ArgumentCaptor.forClass(AnalysisSuggestion.class);

        verify(suggestionRepository).save(suggestionCaptor.capture());

        assertEquals(
                SuggestionSource.JAVA,
                suggestionCaptor.getValue().getSource()
        );

        assertEquals(
                101L,
                suggestionCaptor.getValue().getAnalysisSkillId()
        );

        ArgumentCaptor<SuggestionEvidence> evidenceCaptor =
                ArgumentCaptor.forClass(SuggestionEvidence.class);

        verify(evidenceRepository).save(evidenceCaptor.capture());

        assertEquals(
                EvidenceSource.JD,
                evidenceCaptor.getValue().getEvidenceSource()
        );
    }

    @Test
    void shouldPersistAiSuggestionWithoutAnalysisSkill() {
        var command = new CvImprovementSuggestionPersistenceService.SuggestionCommand(
                null,
                SuggestionType.CV_FORMAT,
                SuggestionPriority.MEDIUM,
                "Sử dụng tiêu đề mục rõ ràng.",
                EvidenceSource.CV,
                "Professional Experience"
        );

        assertEquals(
                1,
                service.saveAiSuggestions(1L, List.of(command))
        );

        ArgumentCaptor<AnalysisSuggestion> captor =
                ArgumentCaptor.forClass(AnalysisSuggestion.class);

        verify(suggestionRepository).save(captor.capture());

        assertEquals(
                SuggestionSource.AI,
                captor.getValue().getSource()
        );

        assertEquals(
                null,
                captor.getValue().getAnalysisSkillId()
        );
    }

    @Test
    void shouldSkipJavaSkillGapWhenSkillIsNotMissing() {
        when(missingSkill.getMatchStatus())
                .thenReturn(SkillMatchStatus.MATCHED);

        var command = new CvImprovementSuggestionPersistenceService.SuggestionCommand(
                101L,
                SuggestionType.SKILL_GAP,
                SuggestionPriority.HIGH,
                "Bổ sung Spring Boot.",
                EvidenceSource.JD,
                "Spring Boot"
        );

        assertEquals(
                0,
                service.saveJavaSuggestions(1L, List.of(command))
        );

        verify(suggestionRepository, never())
                .save(any(AnalysisSuggestion.class));

        verify(evidenceRepository, never())
                .save(any(SuggestionEvidence.class));
    }

    @Test
    void shouldRejectAiSkillGapCommand() {
        var command = new CvImprovementSuggestionPersistenceService.SuggestionCommand(
                null,
                SuggestionType.SKILL_GAP,
                SuggestionPriority.HIGH,
                "AI must not create this type.",
                EvidenceSource.JD,
                "Spring Boot"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.saveAiSuggestions(1L, List.of(command))
        );

        verify(suggestionRepository, never())
                .save(any(AnalysisSuggestion.class));
    }

    @Test
    void bothPersistenceMethodsMustUseRequiresNewTransactions() throws Exception {
        Method javaMethod =
                CvImprovementSuggestionPersistenceService.class.getMethod(
                        "saveJavaSuggestions",
                        Long.class,
                        List.class
                );

        Method aiMethod =
                CvImprovementSuggestionPersistenceService.class.getMethod(
                        "saveAiSuggestions",
                        Long.class,
                        List.class
                );

        assertEquals(
                Propagation.REQUIRES_NEW,
                javaMethod.getAnnotation(Transactional.class).propagation()
        );

        assertEquals(
                Propagation.REQUIRES_NEW,
                aiMethod.getAnnotation(Transactional.class).propagation()
        );
    }
}
