package com.smartcv.persistence.entity.analysis;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.scoring.ScoreConfig;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "analyses")
@Getter
public class Analysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Người sở hữu lượt phân tích
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // CV được sử dụng để phân tích
    // Có thể NULL nếu CV bị xóa sau này
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cv_id")
    private Cv cv;

    // Cấu hình trọng số được sử dụng
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "score_config_id", nullable = false)
    private ScoreConfig scoreConfig;

    // Trạng thái phân tích
    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('PENDING','RUNNING','COMPLETED','PARTIAL','FAILED')"
    )
    private AnalysisStatus status = AnalysisStatus.PENDING;

    // Tổng điểm
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(name = "total_score", precision = 5, scale = 2)
    private BigDecimal totalScore;

    // Điểm Hard Skills
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(name = "hard_skill_score", precision = 5, scale = 2)
    private BigDecimal hardSkillScore;

    // Điểm Related Skills
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(name = "related_skill_score", precision = 5, scale = 2)
    private BigDecimal relatedSkillScore;

    // Điểm Soft Skills
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(name = "soft_skill_score", precision = 5, scale = 2)
    private BigDecimal softSkillScore;

    // Điểm ATS
    @DecimalMin("0.00")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    @Column(name = "ats_score", precision = 5, scale = 2)
    private BigDecimal atsScore;

    // Thời điểm tạo lượt phân tích
    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    // Thời điểm bắt đầu xử lý
    @Column(name = "started_at", columnDefinition = "DATETIME(3)")
    private LocalDateTime startedAt;

    // Thời điểm kết thúc xử lý
    @Column(name = "completed_at", columnDefinition = "DATETIME(3)")
    private LocalDateTime completedAt;

    // Constructor phục vụ JPA
    protected Analysis() {
    }

    // Constructor phục vụ tạo lượt phân tích mới
    public Analysis(User user, Cv cv, ScoreConfig scoreConfig) {
        this.user = Objects.requireNonNull(
                user,
                "User không được null"
        );

        this.cv = Objects.requireNonNull(
                cv,
                "CV không được null"
        );

        this.scoreConfig = Objects.requireNonNull(
                scoreConfig,
                "ScoreConfig không được null"
        );

        this.status = AnalysisStatus.PENDING;
    }

    // Bắt đầu xử lý phân tích
    public void start() {
        if (this.status != AnalysisStatus.PENDING) {
            throw new IllegalStateException(
                    "Chỉ Analysis PENDING mới được bắt đầu"
            );
        }

        this.status = AnalysisStatus.RUNNING;
        this.startedAt = LocalDateTime.now();
    }

    /**
     * Khôi phục Analysis bị gián đoạn khi JVM dừng đột ngột.
     *
     * Chỉ cho phép chuyển RUNNING -> PENDING.
     * Các điểm số đã được lưu vẫn được giữ nguyên.
     */
    public void recoverToPending() {
        if (this.status != AnalysisStatus.RUNNING) {
            throw new IllegalStateException(
                    "Chỉ Analysis RUNNING mới được khôi phục"
            );
        }

        this.status = AnalysisStatus.PENDING;
        this.startedAt = null;
        this.completedAt = null;
    }

    // Hoàn thành với trạng thái cuối cùng
    private void finish(AnalysisStatus finalStatus) {
        if (this.status != AnalysisStatus.RUNNING) {
            throw new IllegalStateException(
                    "Chỉ Analysis RUNNING mới được kết thúc"
            );
        }

        if (finalStatus != AnalysisStatus.COMPLETED
                && finalStatus != AnalysisStatus.PARTIAL
                && finalStatus != AnalysisStatus.FAILED) {
            throw new IllegalArgumentException(
                    "Trạng thái kết thúc không hợp lệ"
            );
        }

        this.status = finalStatus;
        this.completedAt = LocalDateTime.now();
    }

    public void markCompleted() {
        finish(AnalysisStatus.COMPLETED);
    }

    public void markPartial() {
        finish(AnalysisStatus.PARTIAL);
    }

    public void markFailed() {
        finish(AnalysisStatus.FAILED);
    }

    /**
     * Cập nhật điểm số sau khi hoàn tất các tác vụ liên quan.
     *
     * Hard/Related/Soft có thể NULL nếu không có dữ liệu đánh giá.
     * ATS bắt buộc phải có điểm nếu TotalScore tồn tại.
     */
    public void updateScores(
            BigDecimal hardSkillScore,
            BigDecimal relatedSkillScore,
            BigDecimal softSkillScore,
            BigDecimal atsScore,
            BigDecimal totalScore
    ) {
        validateScore(hardSkillScore);
        validateScore(relatedSkillScore);
        validateScore(softSkillScore);
        validateScore(atsScore);
        validateScore(totalScore);

        if (totalScore != null && atsScore == null) {
            throw new IllegalArgumentException(
                    "Không thể có tổng điểm khi thiếu điểm ATS"
            );
        }

        this.hardSkillScore = hardSkillScore;
        this.relatedSkillScore = relatedSkillScore;
        this.softSkillScore = softSkillScore;
        this.atsScore = atsScore;
        this.totalScore = totalScore;
    }

    private void validateScore(BigDecimal score) {
        if (score == null) {
            return;
        }

        if (score.compareTo(BigDecimal.ZERO) < 0
                || score.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException(
                    "Điểm số phải nằm trong khoảng 0 đến 100"
            );
        }
    }
}