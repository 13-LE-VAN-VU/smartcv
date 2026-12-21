package com.smartcv.skill.discovery;

/**
 * Compatibility facade for existing skill-discovery callers.
 * Shared normalization rules live in com.smartcv.skill.SkillNameNormalizer.
 */
public final class SkillNameNormalizer {

    private SkillNameNormalizer() {
    }

    public static String normalize(String value) {
        return com.smartcv.skill.SkillNameNormalizer.normalize(value);
    }
}
