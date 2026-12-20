package com.smartcv.persistence.entity.skill;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillRelationshipTest {

    @Test
    void shouldCreateDirectedRelationshipBetweenHardSkills() {
        Skill required = new Skill("Java", SkillType.HARD, "Language");
        Skill candidate = new Skill("Spring Boot", SkillType.HARD, "Framework");

        SkillRelationship relationship = new SkillRelationship(
                required,
                candidate,
                "RELATED_TO",
                "Approved relationship rationale",
                10
        );

        assertSame(required, relationship.getRequiredSkill());
        assertSame(candidate, relationship.getCandidateSkill());
        assertEquals("RELATED_TO", relationship.getRelationshipType());
        assertEquals("Approved relationship rationale", relationship.getRationale());
        assertEquals(Short.valueOf((short) 10), relationship.getPriority());
        assertEquals(SkillRelationshipStatus.ACTIVE, relationship.getStatus());
    }

    @Test
    void shouldRejectSelfRelationship() {
        Skill skill = new Skill("Java", SkillType.HARD, "Language");

        assertThrows(IllegalArgumentException.class, () ->
                new SkillRelationship(skill, skill, "RELATED_TO", "Rationale", 1)
        );
    }

    @Test
    void shouldRejectSoftSkillRelationship() {
        Skill required = new Skill("Java", SkillType.HARD, "Language");
        Skill candidate = new Skill("Communication", SkillType.SOFT, "Soft skill");

        assertThrows(IllegalArgumentException.class, () ->
                new SkillRelationship(
                        required, candidate, "RELATED_TO", "Rationale", 1
                )
        );
    }

    @Test
    void shouldRejectInvalidPriority() {
        Skill required = new Skill("Java", SkillType.HARD, "Language");
        Skill candidate = new Skill("Spring Boot", SkillType.HARD, "Framework");

        assertThrows(IllegalArgumentException.class, () ->
                new SkillRelationship(
                        required, candidate, "RELATED_TO", "Rationale", 0
                )
        );
        assertThrows(IllegalArgumentException.class, () ->
                new SkillRelationship(
                        required, candidate, "RELATED_TO", "Rationale", 10001
                )
        );
    }

    @Test
    void shouldRejectBlankRationale() {
        Skill required = new Skill("Java", SkillType.HARD, "Language");
        Skill candidate = new Skill("Spring Boot", SkillType.HARD, "Framework");

        assertThrows(IllegalArgumentException.class, () ->
                new SkillRelationship(
                        required, candidate, "RELATED_TO", "  ", 1
                )
        );
    }

    @Test
    void shouldAllowChangingRelationshipStatus() {
        Skill required = new Skill("Java", SkillType.HARD, "Language");
        Skill candidate = new Skill("Spring Boot", SkillType.HARD, "Framework");
        SkillRelationship relationship = new SkillRelationship(
                required, candidate, "RELATED_TO", "Rationale", 1
        );

        relationship.changeStatus(SkillRelationshipStatus.INACTIVE);

        assertEquals(SkillRelationshipStatus.INACTIVE, relationship.getStatus());
    }
}
