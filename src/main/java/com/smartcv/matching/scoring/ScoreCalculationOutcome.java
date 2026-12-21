package com.smartcv.matching.scoring;

import java.util.List;

/** Kết quả tính điểm sau khi đã lưu các thành phần có thể tính được. */
public record ScoreCalculationOutcome(boolean complete, List<String> incompleteComponents) {
    public ScoreCalculationOutcome {
        incompleteComponents = incompleteComponents == null ? List.of() : List.copyOf(incompleteComponents);
        if (complete && !incompleteComponents.isEmpty()) {
            throw new IllegalArgumentException("A complete score outcome cannot contain incomplete components");
        }
    }
}
