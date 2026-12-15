package com.smartcv.persistence.entity.scoring;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "score_configs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ScoreConfig {

    private static final BigDecimal MIN_WEIGHT =
            new BigDecimal("0.01");

    private static final BigDecimal MAX_WEIGHT =
            new BigDecimal("100.00");

    private static final BigDecimal TOTAL_WEIGHT =
            new BigDecimal("100.00");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Positive
    @Column(name = "version", nullable = false, unique = true)
    private Integer version;

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(
            name = "hard_skill_weight",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal hardSkillWeight;

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(
            name = "related_skill_weight",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal relatedSkillWeight;

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(
            name = "soft_skill_weight",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal softSkillWeight;

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(
            name = "ats_weight",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal atsWeight;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('ACTIVE','INACTIVE')"
    )
    private ScoreConfigStatus status;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    @Column(
            name = "activated_at",
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime activatedAt;

    /**
     * Tạo cấu hình mới.
     *
     * Cấu hình mới luôn bắt đầu ở trạng thái INACTIVE.
     */
    public ScoreConfig(
            Integer version,
            BigDecimal hardSkillWeight,
            BigDecimal relatedSkillWeight,
            BigDecimal softSkillWeight,
            BigDecimal atsWeight
    ) {
        this.version = version;

        updateWeightValues(
                hardSkillWeight,
                relatedSkillWeight,
                softSkillWeight,
                atsWeight
        );

        this.status = ScoreConfigStatus.INACTIVE;
    }

    /**
     * Cập nhật trọng số.
     *
     * Chỉ cho phép chỉnh sửa cấu hình chưa từng được kích hoạt.
     */
    public void updateWeights(
            BigDecimal hardSkillWeight,
            BigDecimal relatedSkillWeight,
            BigDecimal softSkillWeight,
            BigDecimal atsWeight
    ) {
        if (this.status == ScoreConfigStatus.ACTIVE
                || this.activatedAt != null) {

            throw new IllegalStateException(
                    "Không thể chỉnh sửa cấu hình đã từng được kích hoạt."
            );
        }

        updateWeightValues(
                hardSkillWeight,
                relatedSkillWeight,
                softSkillWeight,
                atsWeight
        );
    }

    /**
     * Kích hoạt cấu hình.
     */
    public void activate() {
        if (this.status == ScoreConfigStatus.ACTIVE) {
            return;
        }

        this.status = ScoreConfigStatus.ACTIVE;

        if (this.activatedAt == null) {
            this.activatedAt = LocalDateTime.now();
        }
    }

    /**
     * Vô hiệu hóa cấu hình.
     *
     * activatedAt được giữ lại để đánh dấu cấu hình
     * đã từng được kích hoạt.
     */
    public void deactivate() {
        if (this.status == ScoreConfigStatus.INACTIVE) {
            return;
        }

        if (this.activatedAt == null) {
            this.activatedAt = LocalDateTime.now();
        }

        this.status = ScoreConfigStatus.INACTIVE;
    }

    /**
     * Kiểm tra và cập nhật bốn trọng số.
     */
    private void updateWeightValues(
            BigDecimal hardSkillWeight,
            BigDecimal relatedSkillWeight,
            BigDecimal softSkillWeight,
            BigDecimal atsWeight
    ) {
        validateWeights(
                hardSkillWeight,
                relatedSkillWeight,
                softSkillWeight,
                atsWeight
        );

        this.hardSkillWeight = hardSkillWeight;
        this.relatedSkillWeight = relatedSkillWeight;
        this.softSkillWeight = softSkillWeight;
        this.atsWeight = atsWeight;
    }

    /**
     * Đảm bảo:
     * - Mỗi trọng số > 0 và <= 100.
     * - Tổng trọng số = 100.
     */
    private void validateWeights(
            BigDecimal hardSkillWeight,
            BigDecimal relatedSkillWeight,
            BigDecimal softSkillWeight,
            BigDecimal atsWeight
    ) {
        validateSingleWeight(hardSkillWeight);
        validateSingleWeight(relatedSkillWeight);
        validateSingleWeight(softSkillWeight);
        validateSingleWeight(atsWeight);

        BigDecimal total = hardSkillWeight
                .add(relatedSkillWeight)
                .add(softSkillWeight)
                .add(atsWeight);

        if (total.compareTo(TOTAL_WEIGHT) != 0) {
            throw new IllegalArgumentException(
                    "Tổng bốn trọng số phải bằng 100."
            );
        }
    }

    /**
     * Kiểm tra một trọng số riêng lẻ.
     */
    private void validateSingleWeight(BigDecimal weight) {
        Objects.requireNonNull(
                weight,
                "Trọng số không được null."
        );

        if (weight.compareTo(MIN_WEIGHT) < 0
                || weight.compareTo(MAX_WEIGHT) > 0) {

            throw new IllegalArgumentException(
                    "Trọng số phải lớn hơn 0 và không vượt quá 100."
            );
        }
    }
}