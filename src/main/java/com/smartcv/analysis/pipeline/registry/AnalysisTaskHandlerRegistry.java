package com.smartcv.analysis.pipeline.registry;

import com.smartcv.analysis.pipeline.handler.AnalysisTaskHandler;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Registry quản lý các Handler xử lý Analysis Task.
 *
 * Tự động nhận các Handler được Spring quản lý
 * và ánh xạ theo AnalysisTaskType.
 *
 * Fail Fast:
 * Spring không được phép khởi động nếu thiếu
 * bất kỳ Handler bắt buộc nào của Analysis Pipeline V1.
 */
@Component
public class AnalysisTaskHandlerRegistry {

    /**
     * Các Task bắt buộc phải có Handler trong Pipeline V1.
     *
     * PDF_EXTRACTION không thuộc Analysis Pipeline
     * nên không nằm trong danh sách này.
     */
    private static final Set<AnalysisTaskType> REQUIRED_TASK_TYPES =
            Set.of(
                    AnalysisTaskType.CV_STATISTICS,
                    AnalysisTaskType.SKILL_MATCHING,
                    AnalysisTaskType.ATS_EVALUATION,
                    AnalysisTaskType.SEMANTIC_MATCHING,
                    AnalysisTaskType.CONTEXT_CLASSIFICATION,
                    AnalysisTaskType.SCORE_CALCULATION,
                    AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
            );

    private final Map<AnalysisTaskType, AnalysisTaskHandler> handlers;

    public AnalysisTaskHandlerRegistry(
            List<AnalysisTaskHandler> handlerList
    ) {
        Map<AnalysisTaskType, AnalysisTaskHandler> registry =
                new EnumMap<>(AnalysisTaskType.class);

        Objects.requireNonNull(
                handlerList,
                "Analysis Task Handler list must not be null"
        );

        // 1. Đăng ký Handler theo TaskType.
        for (AnalysisTaskHandler handler : handlerList) {

            Objects.requireNonNull(
                    handler,
                    "Analysis Task Handler must not be null"
            );

            AnalysisTaskType taskType = Objects.requireNonNull(
                    handler.getTaskType(),
                    "Handler task type must not be null"
            );

            AnalysisTaskHandler existingHandler =
                    registry.putIfAbsent(taskType, handler);

            // Không cho phép hai Handler cùng xử lý một loại Task.
            if (existingHandler != null) {
                throw new IllegalStateException(
                        "Duplicate Analysis Task Handler for type: "
                                + taskType
                );
            }
        }

        // 2. Kiểm tra đầy đủ các Handler bắt buộc.
        validateRequiredHandlers(registry);

        // 3. Đóng băng Registry sau khi khởi tạo.
        this.handlers = Map.copyOf(registry);
    }

    /**
     * Kiểm tra tất cả Handler bắt buộc đã được đăng ký.
     *
     * Nếu thiếu Handler, ném IllegalStateException
     * để Spring khởi động thất bại.
     */
    private void validateRequiredHandlers(
            Map<AnalysisTaskType, AnalysisTaskHandler> registry
    ) {
        Set<AnalysisTaskType> missingTaskTypes =
                EnumSet.copyOf(REQUIRED_TASK_TYPES);

        missingTaskTypes.removeAll(registry.keySet());

        if (!missingTaskTypes.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required Analysis Task Handler(s): "
                            + missingTaskTypes
            );
        }
    }

    /**
     * Lấy Handler bắt buộc theo loại Task.
     *
     * @param taskType loại Task cần xử lý
     * @return Handler tương ứng
     */
    public AnalysisTaskHandler getRequiredHandler(
            AnalysisTaskType taskType
    ) {
        Objects.requireNonNull(
                taskType,
                "Task type must not be null"
        );

        AnalysisTaskHandler handler = handlers.get(taskType);

        if (handler == null) {
            throw new IllegalStateException(
                    "No Analysis Task Handler registered for type: "
                            + taskType
            );
        }

        return handler;
    }

    /**
     * Kiểm tra một loại Task đã có Handler hay chưa.
     */
    public boolean hasHandler(AnalysisTaskType taskType) {
        return taskType != null && handlers.containsKey(taskType);
    }
}
