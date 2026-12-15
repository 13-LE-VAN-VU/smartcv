package com.smartcv.skill.discovery;

public record SkillDiscoveryPersistenceResult(
        int proposalsReceived,
        int persisted,
        int skippedInvalid,
        int skippedCatalog,
        int skippedDuplicate
) {
}
