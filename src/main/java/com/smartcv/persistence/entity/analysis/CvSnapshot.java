package com.smartcv.persistence.entity.analysis;

import com.smartcv.persistence.entity.cv.CvExtractionStatus;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "cv_snapshots")
@Getter
public class CvSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Mỗi Analysis chỉ có một CV Snapshot
    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "analysis_id",
            nullable = false,
            unique = true
    )
    private Analysis analysis;

    // Nội dung văn bản trích xuất từ CV
    @Column(name = "extracted_text", columnDefinition = "LONGTEXT")
    private String extractedText;

    // Trạng thái trích xuất PDF
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "extraction_status",
            nullable = false,
            columnDefinition = "ENUM('COMPLETED','FAILED')"
    )
    private CvExtractionStatus extractionStatus;

    @Size(max = 100)
    @Column(name = "extraction_error_code", length = 100)
    private String extractionErrorCode;

    // Số trang CV
    @Min(1)
    @Column(name = "page_count")
    private Integer pageCount;

    // Số từ
    @Min(0)
    @Column(name = "word_count")
    private Integer wordCount;

    // Số ký tự
    @Min(0)
    @Column(name = "character_count")
    private Integer characterCount;

    // Có email hay không
    @Column(name = "has_email")
    private Boolean hasEmail;

    // Có số điện thoại hay không
    @Column(name = "has_phone")
    private Boolean hasPhone;

    // Nhóm hồ sơ ứng viên
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "candidate_profile",
            nullable = false,
            columnDefinition = "ENUM('EARLY_CAREER','EXPERIENCED','UNKNOWN')"
    )
    private CandidateProfile candidateProfile =
            CandidateProfile.UNKNOWN;

    // Nguồn xác định hồ sơ
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "profile_detection_source",
            nullable = false,
            columnDefinition = "ENUM('AI','JAVA','DEFAULT_UNKNOWN')"
    )
    private ProfileDetectionSource profileDetectionSource =
            ProfileDetectionSource.DEFAULT_UNKNOWN;

    // Lý do xác định hồ sơ
    @Column(name = "profile_detection_reason", columnDefinition = "TEXT")
    private String profileDetectionReason;

    // Bằng chứng JSON, lưu dưới dạng chuỗi LONGTEXT
    @Column(
            name = "profile_detection_evidence",
            columnDefinition = "LONGTEXT"
    )
    private String profileDetectionEvidence;

    // Thời điểm tạo Snapshot
    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected CvSnapshot() {
    }

    public CvSnapshot(
            Analysis analysis,
            CvExtractionStatus extractionStatus) {

        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis không được null"
        );

        this.extractionStatus = Objects.requireNonNull(
                extractionStatus,
                "ExtractionStatus không được null"
        );

        this.candidateProfile = CandidateProfile.UNKNOWN;
        this.profileDetectionSource =
                ProfileDetectionSource.DEFAULT_UNKNOWN;
    }

    /**
     * Khởi tạo nội dung CV đã được trích xuất từ CV gốc.
     *
     * Chỉ lưu nội dung và số trang.
     * Không thực hiện thống kê tại bước này.
     *
     * Task CV_STATISTICS sẽ đảm nhiệm việc tính:
     * - Số từ.
     * - Số ký tự.
     * - Email.
     * - Số điện thoại.
     */
    public void initializeExtractedContent(
            String extractedText,
            Integer pageCount) {

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalArgumentException(
                    "Nội dung CV không được rỗng"
            );
        }

        if (pageCount == null || pageCount <= 0) {
            throw new IllegalArgumentException(
                    "Số trang phải lớn hơn 0"
            );
        }

        this.extractedText = extractedText;
        this.extractionStatus = CvExtractionStatus.COMPLETED;
        this.extractionErrorCode = null;
        this.pageCount = pageCount;

        // Chưa thực hiện thống kê
        this.wordCount = null;
        this.characterCount = null;
        this.hasEmail = null;
        this.hasPhone = null;
    }




    /**
     * Cập nhật kết quả thống kê CV.
     *
     * Chỉ được thực hiện sau khi PDF đã trích xuất thành công.
     * Không thay đổi nội dung CV, số trang hoặc trạng thái trích xuất.
     */
    public void updateStatistics(
            int wordCount,
            int characterCount,
            boolean hasEmail,
            boolean hasPhone
    ) {
        if (this.extractionStatus != CvExtractionStatus.COMPLETED) {
            throw new IllegalStateException(
                    "Chỉ có thể thống kê CV đã trích xuất thành công"
            );
        }

        if (this.extractedText == null || this.extractedText.isBlank()) {
            throw new IllegalStateException(
                    "Không có nội dung CV để thống kê"
            );
        }

        if (wordCount < 0 || characterCount < 0) {
            throw new IllegalArgumentException(
                    "Số từ và số ký tự không được âm"
            );
        }

        this.wordCount = wordCount;
        this.characterCount = characterCount;
        this.hasEmail = hasEmail;
        this.hasPhone = hasPhone;
    }


    // Cập nhật trạng thái trích xuất thất bại
    public void markExtractionFailed(String errorCode) {

        if (errorCode == null || errorCode.isBlank()) {
            throw new IllegalArgumentException(
                    "ErrorCode không được rỗng"
            );
        }

        this.extractionStatus = CvExtractionStatus.FAILED;
        this.extractionErrorCode = errorCode;
        this.extractedText = null;
        this.pageCount = null;
        this.wordCount = null;
        this.characterCount = null;
        this.hasEmail = null;
        this.hasPhone = null;
    }

    // Cập nhật kết quả nhận diện hồ sơ ứng viên
    public void updateProfileDetection(
            CandidateProfile candidateProfile,
            ProfileDetectionSource source,
            String reason,
            String evidenceJson) {

        this.candidateProfile = Objects.requireNonNull(
                candidateProfile,
                "CandidateProfile không được null"
        );

        this.profileDetectionSource = Objects.requireNonNull(
                source,
                "ProfileDetectionSource không được null"
        );

        this.profileDetectionReason = reason;
        this.profileDetectionEvidence = evidenceJson;
    }
}
