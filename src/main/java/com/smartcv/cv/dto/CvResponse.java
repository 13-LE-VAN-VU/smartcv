package com.smartcv.cv.dto;

import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;

import java.time.LocalDateTime;

/**
 * Thông tin CV trả về cho frontend.
 *
 * Không trả storagePath hoặc extractedText để tránh lộ đường dẫn lưu trữ
 * và tránh gửi nội dung CV lớn trong các response danh sách.
 */
public record CvResponse(
        Long id,
        String fileName,
        Long fileSizeBytes,
        Integer pageCount,
        CvExtractionStatus extractionStatus,
        String extractionErrorCode,
        LocalDateTime uploadedAt
) {

    public static CvResponse from(Cv cv) {
        return new CvResponse(
                cv.getId(),
                cv.getFileName(),
                cv.getFileSizeBytes(),
                cv.getPageCount(),
                cv.getExtractionStatus(),
                cv.getExtractionErrorCode(),
                cv.getUploadedAt()
        );
    }
}
