package com.smartcv.persistence.entity.analysis;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(
        name = "analysis_tasks",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_tasks_analysis_type",
                        columnNames = {"analysis_id", "task_type"}
                ),
                @UniqueConstraint(
                        name = "uk_tasks_analysis_id_id",
                        columnNames = {"analysis_id", "id"}
                )
        }
)
@Getter
public class AnalysisTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "task_type",
            nullable = false,
            columnDefinition = "ENUM('PDF_EXTRACTION',"
                    + "'CV_STATISTICS',"
                    + "'SKILL_MATCHING',"
                    + "'SEMANTIC_MATCHING',"
                    + "'CONTEXT_CLASSIFICATION',"
                    + "'ATS_EVALUATION',"
                    + "'SCORE_CALCULATION',"
                    + "'CV_IMPROVEMENT_SUGGESTION')"
    )
    private AnalysisTaskType taskType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('PENDING','RUNNING',"
                    + "'COMPLETED','FAILED','SKIPPED','NOT_APPLICABLE')"
    )
    private AnalysisTaskStatus status;

    @Size(max = 100)
    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected AnalysisTask() {
    }

    public AnalysisTask(Analysis analysis, AnalysisTaskType taskType) {
        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis must not be null"
        );

        this.taskType = Objects.requireNonNull(
                taskType,
                "Task type must not be null"
        );

        this.status = AnalysisTaskStatus.PENDING;
    }

    /**
     * Chuyển task từ PENDING sang RUNNING.
     */
    public void start() {
        if (this.status != AnalysisTaskStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING task can be started"
            );
        }

        this.status = AnalysisTaskStatus.RUNNING;
        this.startedAt = LocalDateTime.now();
        this.completedAt = null;
        this.errorCode = null;
        this.message = null;
    }

    /**
     * Khôi phục Task bị gián đoạn khi JVM dừng đột ngột.
     *
     * Chỉ cho phép chuyển RUNNING -> PENDING.
     * Task được thực thi lại trên bản ghi hiện tại.
     */
    public void recoverToPending() {
        if (this.status != AnalysisTaskStatus.RUNNING) {
            throw new IllegalStateException(
                    "Chỉ Task RUNNING mới được khôi phục"
            );
        }

        this.status = AnalysisTaskStatus.PENDING;
        this.startedAt = null;
        this.completedAt = null;
        this.errorCode = null;
        this.message = null;
    }

    /**
     * Đánh dấu task hoàn thành.
     */
    public void complete(String message) {
        if (this.status != AnalysisTaskStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only RUNNING task can be completed"
            );
        }

        this.status = AnalysisTaskStatus.COMPLETED;
        this.completedAt = LocalDateTime.now();
        this.errorCode = null;
        this.message = message;
    }

    /**
     * Đánh dấu task thất bại.
     */
    public void fail(String errorCode, String message) {
        if (this.status != AnalysisTaskStatus.RUNNING) {
            throw new IllegalStateException(
                    "Only RUNNING task can be failed"
            );
        }

        if (errorCode == null || errorCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Error code must not be blank"
            );
        }

        if (errorCode.length() > 100) {
            throw new IllegalArgumentException(
                    "Error code must not exceed 100 characters"
            );
        }

        this.status = AnalysisTaskStatus.FAILED;
        this.errorCode = errorCode;
        this.message = message;
        this.completedAt = LocalDateTime.now();
    }

    /**
     * Bỏ qua task do điều kiện xử lý hoặc phụ thuộc.
     */
    public void skip(String message) {
        if (this.status != AnalysisTaskStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING task can be skipped"
            );
        }

        this.status = AnalysisTaskStatus.SKIPPED;
        this.message = message;
        this.completedAt = LocalDateTime.now();
    }

    /**
     * Đánh dấu task không áp dụng.
     */
    public void markNotApplicable(String message) {
        if (this.status != AnalysisTaskStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING task can be marked NOT_APPLICABLE"
            );
        }

        this.status = AnalysisTaskStatus.NOT_APPLICABLE;
        this.message = message;
        this.completedAt = LocalDateTime.now();
    }
}
