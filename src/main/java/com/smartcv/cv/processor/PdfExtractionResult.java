package com.smartcv.cv.processor;

/**
 * Kết quả trích xuất nội dung từ PDF.
 */
public record PdfExtractionResult(
        String extractedText,
        int pageCount
) {
}
