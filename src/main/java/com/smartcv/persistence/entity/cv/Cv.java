package com.smartcv.persistence.entity.cv;

import com.smartcv.persistence.entity.account.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "cvs")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class Cv {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Người sở hữu CV.
     * Một User có thể sở hữu nhiều CV.
     */
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotBlank
    @Size(max = 255)
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @NotBlank
    @Size(max = 500)
    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @NotNull
    @Positive
    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Positive
    @Column(name = "page_count")
    private Integer pageCount;

    /**
     * Nội dung văn bản được trích xuất từ PDF.
     */
    @Column(name = "extracted_text", columnDefinition = "LONGTEXT")
    private String extractedText;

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

    @CreationTimestamp
    @Column(
            name = "uploaded_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime uploadedAt;

    /**
     * Khởi tạo CV.
     *
     * extractionStatus phải là COMPLETED hoặc FAILED
     * vì database hiện không có trạng thái PENDING.
     */
    public Cv(
            User user,
            String fileName,
            String storagePath,
            Long fileSizeBytes,
            CvExtractionStatus extractionStatus
    ) {
        this.user = Objects.requireNonNull(user, "User must not be null");
        this.fileName = Objects.requireNonNull(fileName, "File name must not be null");
        this.storagePath = Objects.requireNonNull(storagePath, "Storage path must not be null");
        this.fileSizeBytes = Objects.requireNonNull(fileSizeBytes, "File size must not be null");
        this.extractionStatus = Objects.requireNonNull(
                extractionStatus,
                "Extraction status must not be null"
        );
    }

    /**
     * Cập nhật kết quả trích xuất thành công.
     */
    public void markExtractionCompleted(
            String extractedText,
            Integer pageCount
    ) {
        this.extractedText = Objects.requireNonNull(
                extractedText,
                "Extracted text must not be null"
        );

        this.pageCount = pageCount;
        this.extractionStatus = CvExtractionStatus.COMPLETED;
        this.extractionErrorCode = null;
    }

    /**
     * Cập nhật kết quả trích xuất thất bại.
     */
    public void markExtractionFailed(String errorCode) {
        this.extractionStatus = CvExtractionStatus.FAILED;
        this.extractionErrorCode = errorCode;
        this.extractedText = null;
        this.pageCount = null;
    }
}
