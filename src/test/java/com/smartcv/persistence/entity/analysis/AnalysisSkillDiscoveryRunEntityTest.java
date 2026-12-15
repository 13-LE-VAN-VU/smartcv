package com.smartcv.persistence.entity.analysis;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AnalysisSkillDiscoveryRunEntityTest {

    private final LocalDateTime now = LocalDateTime.of(
            2026, 11, 29, 20, 0
    );

    private AnalysisSkillDiscoveryRun createPending() {
        return new AnalysisSkillDiscoveryRun(mock(Analysis.class));
    }

    @Test
    void createPendingRun() {
        AnalysisSkillDiscoveryRun run = createPending();
        assertEquals(SkillDiscoveryRunStatus.PENDING, run.getStatus());
        assertNull(run.getStartedAt());
        assertNull(run.getCompletedAt());
    }

    @Test
    void startRunWithProviderAndModel() {
        AnalysisSkillDiscoveryRun run = createPending();

        run.start("GROQ", "openai/gpt-oss-120b", now);

        assertEquals("GROQ", run.getProvider());
        assertEquals("openai/gpt-oss-120b", run.getModel());
        assertEquals(now, run.getStartedAt());
        assertEquals(SkillDiscoveryRunStatus.PENDING, run.getStatus());
    }

    @Test
    void completeStartedRun() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);

        run.complete(now.plusSeconds(5));

        assertEquals(SkillDiscoveryRunStatus.COMPLETED, run.getStatus());
        assertEquals(now.plusSeconds(5), run.getCompletedAt());
        assertNull(run.getErrorCode());
    }

    @Test
    void failStartedRunWithErrorCode() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);

        run.fail("AI_PROVIDER_TIMEOUT", now.plusSeconds(5));

        assertEquals(SkillDiscoveryRunStatus.FAILED, run.getStatus());
        assertEquals("AI_PROVIDER_TIMEOUT", run.getErrorCode());
    }

    @Test
    void skipPendingRun() {
        AnalysisSkillDiscoveryRun run = createPending();

        run.skip(now.plusSeconds(1));

        assertEquals(SkillDiscoveryRunStatus.SKIPPED, run.getStatus());
        assertEquals(now.plusSeconds(1), run.getCompletedAt());
        assertNull(run.getStartedAt());
    }

    @Test
    void cannotCompleteBeforeStarting() {
        AnalysisSkillDiscoveryRun run = createPending();
        assertThrows(IllegalStateException.class,
                () -> run.complete(now));
    }

    @Test
    void cannotFinishRunTwice() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);
        run.complete(now.plusSeconds(1));

        assertThrows(IllegalStateException.class,
                () -> run.fail("ERROR", now.plusSeconds(2)));
    }

    @Test
    void rejectBlankProviderAndModel() {
        AnalysisSkillDiscoveryRun run = createPending();
        assertThrows(IllegalArgumentException.class,
                () -> run.start(" ", "model", now));
        assertThrows(IllegalArgumentException.class,
                () -> run.start("GROQ", " ", now));
    }


    @Test
    void cannotStartRunTwice() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);

        assertThrows(IllegalStateException.class,
                () -> run.start("GROQ", "another-model", now.plusSeconds(1)));
    }


    @Test
    void rejectNullAnalysis() {
        assertThrows(NullPointerException.class,
                () -> new AnalysisSkillDiscoveryRun(null));
    }


    @Test
    void recoverInterruptedRun() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);

        run.recoverAfterRestart();

        assertEquals(SkillDiscoveryRunStatus.PENDING, run.getStatus());
        assertNull(run.getStartedAt());
        assertNull(run.getCompletedAt());
        assertEquals("GROQ", run.getProvider());
        assertEquals("model", run.getModel());
    }

    @Test
    void canStartAgainAfterRecovery() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "old-model", now);

        run.recoverAfterRestart();
        run.start("GROQ", "new-model", now.plusMinutes(1));

        assertEquals(now.plusMinutes(1), run.getStartedAt());
        assertEquals("new-model", run.getModel());
        assertEquals(SkillDiscoveryRunStatus.PENDING, run.getStatus());
    }



    @Test
    void canSkipStartedRunWhenAnalysisFails() {
        AnalysisSkillDiscoveryRun run = createPending();
        run.start("GROQ", "model", now);

        run.skip(now.plusMinutes(1));

        assertEquals(
                SkillDiscoveryRunStatus.SKIPPED,
                run.getStatus()
        );

        assertEquals(now, run.getStartedAt());
        assertEquals(now.plusMinutes(1), run.getCompletedAt());
    }



}
