
package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CvStatisticsTaskHandlerTest {

    @Mock
    private CvSnapshotRepository cvSnapshotRepository;

    @InjectMocks
    private CvStatisticsTaskHandler handler;

    private CvSnapshot snapshot;

    private static final Long ANALYSIS_ID = 1L;

    @BeforeEach
    void setUp() {
        // Tạo Snapshot thật, không sử dụng database.
        Analysis analysis = mock(Analysis.class);

        snapshot = new CvSnapshot(
                analysis,
                CvExtractionStatus.COMPLETED
        );
    }

    private void prepareSnapshot(String content, int pageCount) {
        snapshot.initializeExtractedContent(content, pageCount);

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.of(snapshot));
    }

    // 1. Kiểm tra loại Task mà Handler đảm nhiệm.
    @Test
    void getTaskType_shouldReturnCvStatistics() {
        assertEquals(
                AnalysisTaskType.CV_STATISTICS,
                handler.getTaskType()
        );
    }

    // 2. Kiểm tra thống kê số từ, ký tự và Unicode.
    @Test
    void execute_shouldCalculateStatisticsCorrectly() {
        String content = "Java Spring Boot\n"
                + "Lập trình phần mềm";

        prepareSnapshot(content, 2);

        handler.execute(ANALYSIS_ID);

        assertEquals(7, snapshot.getWordCount());
        assertEquals(
                content.codePointCount(0, content.length()),
                snapshot.getCharacterCount()
        );

        assertFalse(snapshot.getHasEmail());
        assertFalse(snapshot.getHasPhone());
    }

    // 3. Kiểm tra nhận diện email.
    @Test
    void execute_shouldDetectEmail() {
        String content = "Contact: Student@Example.com";

        prepareSnapshot(content, 1);

        handler.execute(ANALYSIS_ID);

        assertTrue(snapshot.getHasEmail());
    }

    // 4. Kiểm tra nhận diện số điện thoại Việt Nam.
    @Test
    void execute_shouldDetectVietnamesePhoneNumber() {
        String content = "Phone: 091 234 5678";

        prepareSnapshot(content, 1);

        handler.execute(ANALYSIS_ID);

        assertTrue(snapshot.getHasPhone());
    }

    // 5. Kiểm tra số điện thoại dạng quốc tế.
    @Test
    void execute_shouldDetectInternationalPhoneNumber() {
        String content = "Phone: +84 912 345 678";

        prepareSnapshot(content, 1);

        handler.execute(ANALYSIS_ID);

        assertTrue(snapshot.getHasPhone());
    }

    // 6. Không tìm thấy Snapshot.
    @Test
    void execute_shouldThrowExceptionWhenSnapshotNotFound() {
        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(ANALYSIS_ID)
        );
    }

    // 7. Từ chối Snapshot có trạng thái trích xuất FAILED.
    @Test
    void execute_shouldRejectFailedExtraction() {
        snapshot = new CvSnapshot(
                mock(Analysis.class),
                CvExtractionStatus.FAILED
        );

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.of(snapshot));

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(ANALYSIS_ID)
        );

        assertNull(snapshot.getWordCount());
        assertNull(snapshot.getCharacterCount());
    }

    // 8. Từ chối Analysis ID không hợp lệ.
    @Test
    void execute_shouldRejectInvalidAnalysisId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(0L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(-1L)
        );

        verifyNoInteractions(cvSnapshotRepository);
    }

    // 9. Kiểm tra Handler không làm thay đổi dữ liệu trích xuất.
    @Test
    void execute_shouldPreserveOriginalExtractionData() {
        String content = "Java Developer Nguyen Van A";

        prepareSnapshot(content, 3);

        handler.execute(ANALYSIS_ID);

        assertEquals(content, snapshot.getExtractedText());
        assertEquals(3, snapshot.getPageCount());

        assertEquals(
                CvExtractionStatus.COMPLETED,
                snapshot.getExtractionStatus()
        );

        assertNull(snapshot.getExtractionErrorCode());

        assertEquals(
                5,
                snapshot.getWordCount()
        );
    }

    // 10. Kiểm tra nội dung rỗng không được thống kê.
    @Test
    void execute_shouldRejectEmptyExtractedText() {
        // Dùng constructor để mô phỏng dữ liệu không hợp lệ
        // có thể tồn tại trong database cũ.
        CvSnapshot emptySnapshot = new CvSnapshot(
                mock(Analysis.class),
                CvExtractionStatus.COMPLETED
        );

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.of(emptySnapshot));

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(ANALYSIS_ID)
        );

        assertNull(emptySnapshot.getWordCount());
        assertNull(emptySnapshot.getCharacterCount());
    }
}
