package com.smartcv.persistence.entity.analysis;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "analysis_skill_discovery_runs",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_analysis_skill_discovery_runs_analysis",
                        columnNames = "analysis_id"
                )
        },
        indexes = {
                @Index(
                        name = "idx_analysis_skill_discovery_runs_status",
                        columnList = "status"
                )
        }
)
public class AnalysisSkillDiscoveryRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "analysis_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_analysis_skill_discovery_runs_analysis"
            )
    )
    private Analysis analysis;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('PENDING','COMPLETED','FAILED','SKIPPED')"
    )
    private SkillDiscoveryRunStatus status =
            SkillDiscoveryRunStatus.PENDING;

    @Size(max = 50)
    @Column(name = "provider", length = 50)
    private String provider;

    @Size(max = 150)
    @Column(name = "model", length = 150)
    private String model;

    @Size(max = 100)
    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "started_at", columnDefinition = "DATETIME(3)")
    private LocalDateTime startedAt;

    @Column(name = "completed_at", columnDefinition = "DATETIME(3)")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected AnalysisSkillDiscoveryRun() {
    }

    public AnalysisSkillDiscoveryRun(Analysis analysis) {
        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis must not be null"
        );
        this.status = SkillDiscoveryRunStatus.PENDING;
    }

    /**
     * Bắt đầu xử lý Discovery.
     *
     * PENDING + startedAt != null biểu thị đang xử lý.
     */
    public void start(
            String provider,
            String model,
            LocalDateTime startedAt
    ) {
        requireStatus(SkillDiscoveryRunStatus.PENDING);

        if (this.startedAt != null) {
            throw new IllegalStateException(
                    "Discovery run has already been started"
            );
        }

        this.provider = validateRequiredText(
                provider, 50, "Provider"
        );

        this.model = validateRequiredText(
                model, 150, "Model"
        );

        this.startedAt = Objects.requireNonNull(
                startedAt,
                "Started time must not be null"
        );

        this.completedAt = null;
        this.errorCode = null;
    }

    /**
     * Khôi phục Run bị gián đoạn khi ứng dụng khởi động lại.
     *
     * Chỉ được gọi khi:
     * - Run vẫn ở trạng thái PENDING.
     * - startedAt khác null.
     *
     * Sau khi khôi phục, Run trở về trạng thái PENDING chưa bắt đầu,
     * cho phép Dispatcher gửi lại công việc.
     *
     * Phương thức này giả định ứng dụng chỉ có một instance xử lý.
     */
    public void recoverAfterRestart() {
        requireStatus(SkillDiscoveryRunStatus.PENDING);

        if (this.startedAt == null) {
            throw new IllegalStateException(
                    "Discovery run has not been started"
            );
        }

        this.startedAt = null;
        this.completedAt = null;
        this.errorCode = null;
    }

    public void complete(LocalDateTime completedAt) {
        requireStarted();

        this.completedAt = Objects.requireNonNull(
                completedAt,
                "Completed time must not be null"
        );

        this.errorCode = null;
        this.status = SkillDiscoveryRunStatus.COMPLETED;
    }

    public void fail(
            String errorCode,
            LocalDateTime completedAt
    ) {
        requireStarted();

        this.errorCode = validateRequiredText(
                errorCode, 100, "Error code"
        );

        this.completedAt = Objects.requireNonNull(
                completedAt,
                "Completed time must not be null"
        );

        this.status = SkillDiscoveryRunStatus.FAILED;
    }

    /**
     * Bỏ qua Discovery khi Analysis không đủ điều kiện.
     *
     * Cho phép skip cả Run đã bắt đầu nhưng chưa kết thúc,
     * ví dụ khi Startup Recovery phát hiện Analysis FAILED.
     * startedAt được giữ lại để không mất dấu vết lần xử lý trước.
     */
    public void skip(LocalDateTime completedAt) {
        requireStatus(SkillDiscoveryRunStatus.PENDING);

        this.completedAt = Objects.requireNonNull(
                completedAt,
                "Completed time must not be null"
        );

        this.errorCode = null;
        this.status = SkillDiscoveryRunStatus.SKIPPED;
    }

    private void requireStarted() {
        if (this.startedAt == null
                || this.status != SkillDiscoveryRunStatus.PENDING) {
            throw new IllegalStateException(
                    "Only a started PENDING discovery run can finish"
            );
        }
    }

    private void requireStatus(SkillDiscoveryRunStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException(
                    "Discovery run must be " + expected
            );
        }
    }

    private static String validateRequiredText(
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
}
