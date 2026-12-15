
package com.smartcv.persistence.entity.audit;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "api_logs",
        indexes = {
                @Index(
                        name = "idx_api_logs_analysis_time",
                        columnList = "analysis_id, request_time"
                ),
                @Index(
                        name = "idx_api_logs_task",
                        columnList = "analysis_task_id"
                ),
                @Index(
                        name = "fk_api_logs_task",
                        columnList = "analysis_id, analysis_task_id"
                )
        }
)
public class ApiLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Quan hệ Analysis quản lý việc ghi analysis_id.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    // Cột scalar quản lý việc ghi analysis_task_id.
    @Column(name = "analysis_task_id", nullable = false)
    private Long analysisTaskId;

    // Quan hệ AnalysisTask chỉ đọc hai cột khóa ngoại ghép.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "analysis_id",
                    referencedColumnName = "analysis_id",
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "analysis_task_id",
                    referencedColumnName = "id",
                    insertable = false,
                    updatable = false
            )
    })
    private AnalysisTask analysisTask;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "task_type",
            nullable = false,
            columnDefinition = "ENUM('PDF_EXTRACTION','CV_STATISTICS',"
                    + "'SKILL_MATCHING','SEMANTIC_MATCHING',"
                    + "'CONTEXT_CLASSIFICATION','ATS_EVALUATION',"
                    + "'SCORE_CALCULATION','CV_IMPROVEMENT_SUGGESTION')"
    )
    private AnalysisTaskType taskType;

    @NotBlank
    @Size(max = 100)
    @Column(name = "provider", nullable = false, length = 100)
    private String provider;

    @NotBlank
    @Size(max = 150)
    @Column(name = "model_name", nullable = false, length = 150)
    private String modelName;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('SUCCESS','FAILED')"
    )
    private ApiLogStatus status;

    @Column(
            name = "request_time",
            nullable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime requestTime;

    @Column(
            name = "response_time",
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime responseTime;

    @PositiveOrZero
    @Column(name = "duration_ms")
    private Long durationMs;

    @PositiveOrZero
    @Column(name = "token_usage")
    private Integer tokenUsage;

    @Size(max = 100)
    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    protected ApiLog() {
    }

    public ApiLog(
            Analysis analysis,
            AnalysisTask analysisTask,
            String provider,
            String modelName,
            ApiLogStatus status,
            LocalDateTime requestTime,
            LocalDateTime responseTime,
            Long durationMs,
            Integer tokenUsage,
            String errorCode,
            String errorMessage
    ) {
        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis must not be null"
        );

        this.analysisTask = Objects.requireNonNull(
                analysisTask,
                "AnalysisTask must not be null"
        );

        validateTaskOwnership(analysis, analysisTask);

        // AnalysisTask phải được lưu trước khi tạo ApiLog.
        this.analysisTaskId = Objects.requireNonNull(
                analysisTask.getId(),
                "AnalysisTask must be persisted before creating ApiLog"
        );

        this.taskType = Objects.requireNonNull(
                analysisTask.getTaskType(),
                "Task type must not be null"
        );

        this.provider = validateText(provider, 100, "Provider");

        this.modelName = validateText(modelName, 150, "Model name");

        this.status = Objects.requireNonNull(
                status,
                "Status must not be null"
        );

        this.requestTime = Objects.requireNonNull(
                requestTime,
                "Request time must not be null"
        );

        if (responseTime != null && responseTime.isBefore(requestTime)) {
            throw new IllegalArgumentException(
                    "Response time must not be before request time"
            );
        }

        validateNonNegative(durationMs, "Duration");
        validateNonNegative(tokenUsage, "Token usage");

        if (errorCode != null && errorCode.length() > 100) {
            throw new IllegalArgumentException(
                    "Error code must not exceed 100 characters"
            );
        }

        this.responseTime = responseTime;
        this.durationMs = durationMs;
        this.tokenUsage = tokenUsage;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    private static void validateTaskOwnership(
            Analysis analysis,
            AnalysisTask task
    ) {
        Analysis taskAnalysis = task.getAnalysis();

        boolean sameAnalysis = taskAnalysis == analysis;

        if (!sameAnalysis
                && analysis.getId() != null
                && taskAnalysis.getId() != null) {

            sameAnalysis = analysis.getId().equals(taskAnalysis.getId());
        }

        if (!sameAnalysis) {
            throw new IllegalArgumentException(
                    "AnalysisTask does not belong to the given Analysis"
            );
        }
    }

    private static String validateText(
            String value,
            int maxLength,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        String trimmed = value.trim();

        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " must not exceed "
                            + maxLength + " characters"
            );
        }

        return trimmed;
    }

    private static void validateNonNegative(
            Number value,
            String fieldName
    ) {
        if (value != null && value.longValue() < 0) {
            throw new IllegalArgumentException(
                    fieldName + " must not be negative"
            );
        }
    }
}
