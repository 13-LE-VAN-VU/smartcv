package com.smartcv.skill;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Chuẩn hóa tên kỹ năng thống nhất giữa discovery, catalog và matching.
 * Giữ nguyên dấu câu có ý nghĩa như +, # và dấu chấm.
 */
public final class SkillNameNormalizer {

    private SkillNameNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }

        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");

        return normalized.isEmpty() ? null : normalized;
    }
}
