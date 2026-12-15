package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handler thực hiện thống kê thông tin cơ bản của CV.
 *
 * Nhiệm vụ:
 * - Đếm số từ.
 * - Đếm số ký tự Unicode.
 * - Kiểm tra email.
 * - Kiểm tra số điện thoại Việt Nam.
 *
 * Handler sử dụng nội dung đã được lưu trong CvSnapshot,
 * không thực hiện trích xuất PDF lần nữa.
 */
@Component
public class CvStatisticsTaskHandler implements AnalysisTaskHandler {

    private final CvSnapshotRepository cvSnapshotRepository;

    /**
     * Regex nhận diện email thông dụng.
     *
     * Đây là kiểm tra định dạng cơ bản,
     * không phải xác thực email theo toàn bộ RFC.
     */
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?i)(?<![A-Z0-9._%+-])"
                    + "[A-Z0-9._%+-]+"
                    + "@"
                    + "[A-Z0-9.-]+"
                    + "\\.[A-Z]{2,}"
                    + "(?![A-Z0-9.-])"
    );

    /**
     * Regex nhận diện số điện thoại di động Việt Nam.
     *
     * Hỗ trợ:
     * - 0912345678
     * - 091 234 5678
     * - 091-234-5678
     * - +84912345678
     * - +84 912 345 678
     *
     * Hỗ trợ các đầu số di động phổ biến.
     */
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(?<!\\d)"
                    + "(?:\\+84|0)"
                    + "[\\s.-]?"
                    + "(?:3[2-9]|5[25689]|7[06-9]|8[1-9]|9[0-46-9])"
                    + "(?:[\\s.-]?\\d){7}"
                    + "(?!\\d)"
    );

    public CvStatisticsTaskHandler(
            CvSnapshotRepository cvSnapshotRepository
    ) {
        this.cvSnapshotRepository = cvSnapshotRepository;
    }

    /**
     * Xác định loại Task mà Handler đảm nhiệm.
     */
    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.CV_STATISTICS;
    }

    /**
     * Thực hiện thống kê CV.
     *
     * @param analysisId ID của Analysis cần xử lý.
     */
    @Override
    @Transactional
    public void execute(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID không hợp lệ"
            );
        }

        // 1. Tìm CV Snapshot theo Analysis ID.
        CvSnapshot snapshot = cvSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: "
                                + analysisId
                ));

        // 2. Kiểm tra trạng thái trích xuất PDF.
        if (snapshot.getExtractionStatus()
                != CvExtractionStatus.COMPLETED) {

            throw new IllegalStateException(
                    "CV chưa được trích xuất thành công. "
                            + "Analysis ID: " + analysisId
            );
        }

        // 3. Lấy nội dung CV đã được lưu.
        String extractedText = snapshot.getExtractedText();

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalStateException(
                    "Nội dung CV không tồn tại hoặc rỗng. "
                            + "Analysis ID: " + analysisId
            );
        }

        // 4. Tính số từ.
        int wordCount = countWords(extractedText);

        // 5. Tính số ký tự Unicode.
        int characterCount = countCharacters(extractedText);

        // 6. Kiểm tra email.
        boolean hasEmail = containsEmail(extractedText);

        // 7. Kiểm tra số điện thoại.
        boolean hasPhone = containsPhone(extractedText);

        // 8. Cập nhật kết quả thống kê vào Snapshot.
        snapshot.updateStatistics(
                wordCount,
                characterCount,
                hasEmail,
                hasPhone
        );
    }

    /**
     * Đếm số từ dựa trên khoảng trắng.
     *
     * Chuẩn hóa các loại khoảng trắng Unicode
     * thành một dấu cách trước khi đếm.
     */
    private int countWords(String text) {

        if (text == null || text.isBlank()) {
            return 0;
        }

        String normalizedText = text
                .replaceAll("(?U)\\s+", " ")
                .strip();

        if (normalizedText.isEmpty()) {
            return 0;
        }

        return normalizedText.split(" ").length;
    }

    /**
     * Đếm số ký tự Unicode code point.
     *
     * Bao gồm:
     * - Chữ cái.
     * - Chữ số.
     * - Khoảng trắng.
     * - Dấu câu và ký tự đặc biệt.
     */
    private int countCharacters(String text) {

        if (text == null) {
            return 0;
        }

        return text.codePointCount(0, text.length());
    }

    /**
     * Kiểm tra nội dung có chứa email thông dụng hay không.
     */
    private boolean containsEmail(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        Matcher matcher = EMAIL_PATTERN.matcher(text);

        return matcher.find();
    }

    /**
     * Kiểm tra nội dung có chứa số điện thoại di động Việt Nam
     * theo định dạng được hỗ trợ hay không.
     */
    private boolean containsPhone(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        Matcher matcher = PHONE_PATTERN.matcher(text);

        return matcher.find();
    }
}
