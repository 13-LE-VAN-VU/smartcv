package com.smartcv.persistence.entity.skill;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class DiscoveredSkillEntityTest {

    private final LocalDateTime now = LocalDateTime.of(
            2026, 11, 29, 20, 0
    );

    private DiscoveredSkill createPending() {
        return new DiscoveredSkill(
                "Kubernetes", "kubernetes", SuggestedSkillType.HARD, now
        );
    }

    @Test
    void createPendingSkillWithInitialOccurrence() {
        DiscoveredSkill skill = createPending();

        assertEquals("Kubernetes", skill.getSkillName());
        assertEquals("kubernetes", skill.getNormalizedName());
        assertEquals(SuggestedSkillType.HARD, skill.getSuggestedType());
        assertEquals(DiscoveredSkillStatus.PENDING, skill.getStatus());
        assertEquals(1L, skill.getOccurrenceCount().longValue());
        assertEquals(now, skill.getFirstSeenAt());
        assertEquals(now, skill.getLastSeenAt());
        assertNull(skill.getResolvedSkill());
    }

    @Test
    void rejectBlankSkillName() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiscoveredSkill(" ", "x", SuggestedSkillType.HARD, now));
    }

    @Test
    void rejectBlankNormalizedName() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiscoveredSkill("Kubernetes", " ", SuggestedSkillType.HARD, now));
    }

    @Test
    void rejectNameLongerThan255Characters() {
        String longName = "x".repeat(256);
        assertThrows(IllegalArgumentException.class,
                () -> new DiscoveredSkill(longName, "x", SuggestedSkillType.HARD, now));
    }

    @Test
    void rejectNullSuggestedType() {
        assertThrows(NullPointerException.class,
                () -> new DiscoveredSkill("Kubernetes", "kubernetes", null, now));
    }

    @Test
    void recordOccurrenceIncrementsCountAndUpdatesLastSeen() {
        DiscoveredSkill skill = createPending();
        LocalDateTime later = now.plusDays(1);

        skill.recordOccurrence(later);

        assertEquals(2L, skill.getOccurrenceCount().longValue());
        assertEquals(now, skill.getFirstSeenAt());
        assertEquals(later, skill.getLastSeenAt());
    }

    @Test
    void recurrenceReopensRejectedSkill() {
        DiscoveredSkill skill = createPending();
        skill.reject("Not a skill");

        skill.recordOccurrence(now.plusDays(2));

        assertEquals(2L, skill.getOccurrenceCount().longValue());
        assertEquals(DiscoveredSkillStatus.PENDING, skill.getStatus());
        assertNull(skill.getReviewNote());
    }

    @Test
    void approvePendingSkill() {
        DiscoveredSkill skill = createPending();
        Skill resolved = mock(Skill.class);

        skill.approve(resolved, "Verified by Admin");

        assertEquals(DiscoveredSkillStatus.APPROVED, skill.getStatus());
        assertSame(resolved, skill.getResolvedSkill());
        assertEquals("Verified by Admin", skill.getReviewNote());
    }

    @Test
    void mergePendingSkillIntoExistingSkill() {
        DiscoveredSkill skill = createPending();
        Skill existing = mock(Skill.class);

        skill.mergeInto(existing, null);

        assertEquals(DiscoveredSkillStatus.MERGED, skill.getStatus());
        assertSame(existing, skill.getResolvedSkill());
    }

    @Test
    void rejectPendingSkill() {
        DiscoveredSkill skill = createPending();

        skill.reject("Duplicate or irrelevant");

        assertEquals(DiscoveredSkillStatus.REJECTED, skill.getStatus());
        assertNull(skill.getResolvedSkill());
        assertEquals("Duplicate or irrelevant", skill.getReviewNote());
    }

    @Test
    void cannotModerateSkillMoreThanOnceWithoutReopening() {
        DiscoveredSkill skill = createPending();
        skill.reject("Rejected");

        assertThrows(IllegalStateException.class,
                () -> skill.approve(mock(Skill.class), null));
    }

    @Test
    void rejectReviewNoteLongerThan1000Characters() {
        DiscoveredSkill skill = createPending();
        assertThrows(IllegalArgumentException.class,
                () -> skill.reject("x".repeat(1001)));
    }
}
