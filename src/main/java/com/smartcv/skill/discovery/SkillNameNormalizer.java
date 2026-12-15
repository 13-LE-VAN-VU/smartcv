package com.smartcv.skill.discovery;

import java.text.Normalizer;
import java.util.Locale;

/** Chuẩn hóa bảo thủ: không xóa dấu câu có ý nghĩa trong tên kỹ năng. */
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
