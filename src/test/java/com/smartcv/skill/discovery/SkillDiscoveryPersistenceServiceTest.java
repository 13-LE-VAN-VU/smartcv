
package com.smartcv.skill.discovery;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkillDiscoveryRun;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoverySource;
import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;
import com.smartcv.persistence.repository.analysis.AnalysisUnrecognizedSkillRepository;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillDiscoveryPersistenceServiceTest {

    @Mock
    private AnalysisRepository analysisRepository;

    @Mock
    private AnalysisSkillDiscoveryRunRepository runRepository;

    @Mock
    private AnalysisUnrecognizedSkillRepository unrecognizedRepository;

    @Mock
    private DiscoveredSkillRepository discoveredSkillRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillSynonymRepository skillSynonymRepository;

    @Mock
    private Analysis analysis;

    private SkillDiscoveryPersistenceService service;

    private final LocalDateTime now = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        service = new SkillDiscoveryPersistenceService(
                analysisRepository,
                runRepository,
                unrecognizedRepository,
                discoveredSkillRepository,
                skillRepository,
                skillSynonymRepository
        );

        // Các test persistOne sử dụng Analysis COMPLETED.
        lenient().when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));

        lenient().when(analysis.getStatus())
                .thenReturn(AnalysisStatus.COMPLETED);
    }

    // =========================================================
    // PERSIST ONE
    // =========================================================

    @Test
    void shouldCreateGlobalProposalAndAnalysisOccurrence() {
        when(unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        1L, "kubernetes"
                )).thenReturn(false);

        when(skillRepository.findAll()).thenReturn(List.of());
        when(skillSynonymRepository.findAll()).thenReturn(List.of());

        when(discoveredSkillRepository
                .findByNormalizedNameWithLock("kubernetes"))
                .thenReturn(Optional.empty());

        when(discoveredSkillRepository.saveAndFlush(
                any(DiscoveredSkill.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.persistOne(
                1L,
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.JD,
                "Kubernetes is a container orchestration platform."
        );

        assertEquals(
                SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED,
                result
        );

        verify(discoveredSkillRepository)
                .saveAndFlush(any(DiscoveredSkill.class));

        ArgumentCaptor<com.smartcv.persistence.entity.analysis.AnalysisUnrecognizedSkill> occurrenceCaptor =
                ArgumentCaptor.forClass(com.smartcv.persistence.entity.analysis.AnalysisUnrecognizedSkill.class);
        verify(unrecognizedRepository).saveAndFlush(occurrenceCaptor.capture());
        assertEquals("Kubernetes is a container orchestration platform.",
                occurrenceCaptor.getValue().getAiExplanation());
    }

    @Test
    void shouldIgnoreSkillAlreadyPresentInCatalog() {
        Skill existing = new Skill(
                "Kubernetes",
                SkillType.HARD,
                null
        );

        when(unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        1L, "kubernetes"
                )).thenReturn(false);

        when(skillRepository.findAll())
                .thenReturn(List.of(existing));

        var result = service.persistOne(
                1L,
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.JD
        );

        assertEquals(
                SkillDiscoveryPersistenceService.PersistOneResult.CATALOG_MATCH,
                result
        );

        verify(discoveredSkillRepository, never())
                .findByNormalizedNameWithLock(any());

        verify(unrecognizedRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void shouldNotIncrementGlobalOccurrenceWhenAnalysisAlreadyRecorded() {
        when(unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        1L, "kubernetes"
                )).thenReturn(true);

        var result = service.persistOne(
                1L,
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.JD
        );

        assertEquals(
                SkillDiscoveryPersistenceService.PersistOneResult.ALREADY_RECORDED,
                result
        );

        verify(discoveredSkillRepository, never())
                .findByNormalizedNameWithLock(any());
    }

    @Test
    void shouldReopenRejectedProposalWhenItAppearsAgain() {
        DiscoveredSkill rejected = new DiscoveredSkill(
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                now.minusDays(2)
        );

        rejected.reject("Not a skill");

        when(unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        1L, "kubernetes"
                )).thenReturn(false);

        when(skillRepository.findAll()).thenReturn(List.of());
        when(skillSynonymRepository.findAll()).thenReturn(List.of());

        when(discoveredSkillRepository
                .findByNormalizedNameWithLock("kubernetes"))
                .thenReturn(Optional.of(rejected));

        when(discoveredSkillRepository.saveAndFlush(
                any(DiscoveredSkill.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.persistOne(
                1L,
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.BOTH
        );

        assertEquals(
                SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED,
                result
        );

        assertEquals(
                DiscoveredSkillStatus.PENDING,
                rejected.getStatus()
        );

        assertEquals(2L, rejected.getOccurrenceCount());

        verify(discoveredSkillRepository).saveAndFlush(rejected);
        verify(unrecognizedRepository).saveAndFlush(any());
    }

    @Test
    void shouldNotReopenAlreadyApprovedProposal() {
        Skill approvedSkill = new Skill(
                "Kubernetes",
                SkillType.HARD,
                null
        );

        DiscoveredSkill approved = new DiscoveredSkill(
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                now.minusDays(2)
        );

        approved.approve(approvedSkill, "Approved by admin");

        when(unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        1L, "kubernetes"
                )).thenReturn(false);

        when(skillRepository.findAll()).thenReturn(List.of());
        when(skillSynonymRepository.findAll()).thenReturn(List.of());

        when(discoveredSkillRepository
                .findByNormalizedNameWithLock("kubernetes"))
                .thenReturn(Optional.of(approved));

        var result = service.persistOne(
                1L,
                "Kubernetes",
                "kubernetes",
                SuggestedSkillType.HARD,
                SkillDiscoverySource.CV
        );

        assertEquals(
                SkillDiscoveryPersistenceService.PersistOneResult.ALREADY_RESOLVED,
                result
        );

        verify(unrecognizedRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectPersistWhenAnalysisIsFailed() {
        when(analysis.getStatus()).thenReturn(AnalysisStatus.FAILED);

        assertThrows(
                IllegalStateException.class,
                () -> service.persistOne(
                        1L,
                        "Kubernetes",
                        "kubernetes",
                        SuggestedSkillType.HARD,
                        SkillDiscoverySource.JD
                )
        );

        verify(unrecognizedRepository, never()).saveAndFlush(any());
    }

    // =========================================================
    // PREPARE RUN
    // =========================================================

    @Test
    void shouldCreateRunWhenAnalysisIsCompleted() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.empty());

        var result = service.prepareRun(1L);

        assertEquals(
                SkillDiscoveryPersistenceService.PrepareRunResult.READY_TO_DISPATCH,
                result
        );

        ArgumentCaptor<AnalysisSkillDiscoveryRun> captor =
                ArgumentCaptor.forClass(AnalysisSkillDiscoveryRun.class);

        verify(runRepository).saveAndFlush(captor.capture());

        assertEquals(
                SkillDiscoveryRunStatus.PENDING,
                captor.getValue().getStatus()
        );

        assertNull(captor.getValue().getStartedAt());
    }

    @Test
    void shouldNotPrepareRunWhenAnalysisIsRunning() {
        givenLockedAnalysis(AnalysisStatus.RUNNING);

        var result = service.prepareRun(1L);

        assertEquals(
                SkillDiscoveryPersistenceService.PrepareRunResult.NOT_ELIGIBLE,
                result
        );

        verify(runRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldSkipRunWhenAnalysisIsFailed() {
        givenLockedAnalysis(AnalysisStatus.FAILED);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.empty());

        var result = service.prepareRun(1L);

        assertEquals(
                SkillDiscoveryPersistenceService.PrepareRunResult.SKIPPED,
                result
        );

        ArgumentCaptor<AnalysisSkillDiscoveryRun> captor =
                ArgumentCaptor.forClass(AnalysisSkillDiscoveryRun.class);

        verify(runRepository).saveAndFlush(captor.capture());

        assertEquals(
                SkillDiscoveryRunStatus.SKIPPED,
                captor.getValue().getStatus()
        );
    }

    @Test
    void shouldReturnAlreadyStartedWhenRunHasStarted() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        run.start("GROQ", "model", now);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        var result = service.prepareRun(1L);

        assertEquals(
                SkillDiscoveryPersistenceService.PrepareRunResult.ALREADY_STARTED,
                result
        );

        verify(runRepository, never()).saveAndFlush(any());
    }

    // =========================================================
    // START RUN
    // =========================================================

    @Test
    void shouldStartPendingRunSuccessfully() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        boolean started = service.startRun(
                1L,
                "GROQ",
                "model"
        );

        assertTrue(started);

        assertEquals(
                SkillDiscoveryRunStatus.PENDING,
                run.getStatus()
        );

        assertNotNull(run.getStartedAt());

        verify(runRepository).saveAndFlush(run);
    }

    @Test
    void shouldNotStartRunTwice() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        run.start("GROQ", "model", now);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        boolean started = service.startRun(
                1L,
                "GROQ",
                "model"
        );

        assertFalse(started);

        verify(runRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldNotStartRunWhenAnalysisIsFailed() {
        givenLockedAnalysis(AnalysisStatus.FAILED);
        when(analysis.getId()).thenReturn(1L);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.empty());

        boolean started = service.startRun(
                1L,
                "GROQ",
                "model"
        );

        assertFalse(started);

        verify(runRepository).saveAndFlush(any());
    }

    // =========================================================
    // RECOVERY
    // =========================================================

    @Test
    void shouldCreateRunDuringRecoveryWhenRunDoesNotExist() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.empty());

        boolean shouldDispatch = service.recoverRun(1L);

        assertTrue(shouldDispatch);

        verify(runRepository).saveAndFlush(any(AnalysisSkillDiscoveryRun.class));
    }

    @Test
    void shouldRecoverInterruptedRun() {
        givenLockedAnalysis(AnalysisStatus.PARTIAL);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        run.start("GROQ", "model", now);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        boolean shouldDispatch = service.recoverRun(1L);

        assertTrue(shouldDispatch);

        assertEquals(
                SkillDiscoveryRunStatus.PENDING,
                run.getStatus()
        );

        assertNull(run.getStartedAt());

        verify(runRepository).saveAndFlush(run);
    }

    @Test
    void shouldSkipInterruptedRunWhenAnalysisIsFailed() {
        givenLockedAnalysis(AnalysisStatus.FAILED);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        run.start("GROQ", "model", now);

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        boolean shouldDispatch = service.recoverRun(1L);

        assertFalse(shouldDispatch);

        assertEquals(
                SkillDiscoveryRunStatus.SKIPPED,
                run.getStatus()
        );

        assertEquals(now, run.getStartedAt());

        verify(runRepository).saveAndFlush(run);
    }

    @Test
    void shouldNotRecoverTerminalRun() {
        givenLockedAnalysis(AnalysisStatus.COMPLETED);

        AnalysisSkillDiscoveryRun run =
                new AnalysisSkillDiscoveryRun(analysis);

        run.start("GROQ", "model", now);
        run.complete(now.plusMinutes(1));

        when(runRepository.findByAnalysisIdWithLock(1L))
                .thenReturn(Optional.of(run));

        boolean shouldDispatch = service.recoverRun(1L);

        assertFalse(shouldDispatch);

        assertEquals(
                SkillDiscoveryRunStatus.COMPLETED,
                run.getStatus()
        );

        verify(runRepository, never()).saveAndFlush(any());
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private void givenLockedAnalysis(AnalysisStatus status) {
        when(analysisRepository.findByIdWithLock(1L))
                .thenReturn(Optional.of(analysis));

        when(analysis.getStatus()).thenReturn(status);
    }
}
