package com.smartcv.analysis.pipeline.handler;

import java.util.List;

/** Score components were persisted, but a valid total score could not be produced. */
public class IncompleteScoreCalculationException extends RuntimeException {
    private final List<String> incompleteComponents;

    public IncompleteScoreCalculationException(List<String> incompleteComponents) {
        super("Không thể hoàn tất Match Score. Thiếu thành phần: " + String.join(", ", incompleteComponents));
        this.incompleteComponents = List.copyOf(incompleteComponents);
    }

    public List<String> getIncompleteComponents() {
        return incompleteComponents;
    }
}
