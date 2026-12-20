package com.smartcv.persistence.entity.audit;

import com.smartcv.persistence.entity.account.User;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "admin_logs",
        indexes = {
                @Index(
                        name = "idx_admin_logs_actor_time",
                        columnList = "actor_id, created_at"
                ),
                @Index(
                        name = "idx_admin_logs_target",
                        columnList = "target_type, target_id"
                )
        }
)
public class AdminLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Người thực hiện thao tác quản trị.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "actor_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_admin_logs_actor")
    )
    private User actor;

    @NotBlank
    @Size(max = 100)
    @Column(name = "action_type", nullable = false, length = 100)
    private String actionType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "target_type",
            nullable = false,
            columnDefinition = "ENUM('USER','SKILL','SKILL_SYNONYM','SCORE_CONFIG','DISCOVERED_SKILL','SKILL_RELATIONSHIP')"
    )
    private AdminLogTargetType targetType;

    // ID của đối tượng bị tác động.
    // Không tạo quan hệ vì target có thể thuộc nhiều bảng khác nhau.
    @Positive
    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @NotBlank
    @Size(max = 255)
    @Column(
            name = "target_name_snapshot",
            nullable = false,
            length = 255
    )
    private String targetNameSnapshot;

    // Giá trị trước khi thực hiện thao tác.
    // Lưu dưới dạng JSON String trong LONGTEXT.
    @Column(name = "old_value", columnDefinition = "LONGTEXT")
    private String oldValue;

    // Giá trị sau khi thực hiện thao tác.
    // Lưu dưới dạng JSON String trong LONGTEXT.
    @Column(name = "new_value", columnDefinition = "LONGTEXT")
    private String newValue;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "result",
            nullable = false,
            columnDefinition = "ENUM('SUCCESS','FAILED')"
    )
    private AdminLogResult result;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected AdminLog() {
    }

    public AdminLog(
            User actor,
            String actionType,
            AdminLogTargetType targetType,
            Long targetId,
            String targetNameSnapshot,
            String oldValue,
            String newValue,
            AdminLogResult result,
            String description
    ) {
        this.actor = Objects.requireNonNull(
                actor,
                "Actor must not be null"
        );

        this.actionType = validateText(
                actionType,
                100,
                "Action type"
        );

        this.targetType = Objects.requireNonNull(
                targetType,
                "Target type must not be null"
        );

        this.targetId = Objects.requireNonNull(
                targetId,
                "Target ID must not be null"
        );

        if (targetId <= 0) {
            throw new IllegalArgumentException(
                    "Target ID must be greater than zero"
            );
        }

        this.targetNameSnapshot = validateText(
                targetNameSnapshot,
                255,
                "Target name snapshot"
        );

        this.oldValue = oldValue;
        this.newValue = newValue;

        this.result = Objects.requireNonNull(
                result,
                "Result must not be null"
        );

        this.description = description;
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
}