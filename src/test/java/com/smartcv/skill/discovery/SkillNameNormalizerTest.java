package com.smartcv.skill.discovery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SkillNameNormalizerTest {

    @Test
    void shouldNormalizeCaseAndWhitespace() {
        assertEquals(
                "spring boot",
                SkillNameNormalizer.normalize("  Spring   BOOT  ")
        );
    }

    @Test
    void shouldPreserveMeaningfulPunctuation() {
        assertEquals("c++", SkillNameNormalizer.normalize("C++"));
        assertEquals("c#", SkillNameNormalizer.normalize("C#"));
        assertEquals("node.js", SkillNameNormalizer.normalize("Node.js"));
        assertEquals("java 17+", SkillNameNormalizer.normalize("Java 17+"));
    }

    @Test
    void shouldNormalizeUnicodeCompatibilityCharacters() {
        assertEquals(
                "spring boot",
                SkillNameNormalizer.normalize("Ｓｐｒｉｎｇ　Ｂｏｏｔ")
        );
    }

    @Test
    void shouldReturnNullForNullOrBlankInput() {
        assertNull(SkillNameNormalizer.normalize(null));
        assertNull(SkillNameNormalizer.normalize("  "));
    }
}
