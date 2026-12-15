package com.smartcv.analysis.service;

import com.smartcv.analysis.dto.AnalysisCreateRequest;
import com.smartcv.analysis.dto.AnalysisCreateResponse;
import com.smartcv.analysis.pipeline.event.AnalysisRequestedEvent;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.scoring.ScoreConfig;
import com.smartcv.persistence.entity.scoring.ScoreConfigStatus;

import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.cv.CvRepository;
import com.smartcv.persistence.repository.scoring.ScoreConfigRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AnalysisService {

    private final AnalysisRepository analysisRepository;
    private final AnalysisTaskRepository analysisTaskRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final JdSnapshotRepository jdSnapshotRepository;
    private final CvRepository cvRepository;
    private final UserRepository userRepository;
    private final ScoreConfigRepository scoreConfigRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AnalysisService(
            AnalysisRepository analysisRepository,
            AnalysisTaskRepository analysisTaskRepository,
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            CvRepository cvRepository,
            UserRepository userRepository,
            ScoreConfigRepository scoreConfigRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.analysisRepository = analysisRepository;
        this.analysisTaskRepository = analysisTaskRepository;
        this.cvSnapshotRepository = cvSnapshotRepository;
        this.jdSnapshotRepository = jdSnapshotRepository;
        this.cvRepository = cvRepository;
        this.userRepository = userRepository;
        this.scoreConfigRepository = scoreConfigRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Tạo một yêu cầu phân tích CV.
     *
     * Toàn bộ Analysis, Snapshot và Task được lưu trong
     * cùng một transaction.
     *
     * Event chỉ được xử lý sau khi transaction commit thành công.
     */
    @Transactional
    public AnalysisCreateResponse createAnalysis(
            Long userId,
            AnalysisCreateRequest request
    ) {

        // 1. Kiểm tra tài khoản đang đăng nhập.
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Không tìm thấy tài khoản đang đăng nhập."
                ));

        // 2. Tìm CV thuộc đúng người dùng.
        Cv cv = cvRepository.findByIdAndUser_Id(
                        request.cvId(),
                        userId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy CV hoặc bạn không có quyền truy cập."
                ));

        // 3. Kiểm tra CV đã trích xuất nội dung thành công.
        validateCv(cv);

        // 4. Lấy cấu hình điểm đang ACTIVE.
        // Khóa bản ghi trong transaction để tránh thay đổi
        // cấu hình đồng thời trong lúc tạo Analysis.
        ScoreConfig scoreConfig = scoreConfigRepository
                .findWithLockByStatus(ScoreConfigStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Hệ thống chưa có cấu hình chấm điểm đang hoạt động."
                ));

        // 5. Tạo Analysis.
        Analysis analysis = new Analysis(
                user,
                cv,
                scoreConfig
        );

        // Flush để lấy ID và thời gian tạo từ database.
        Analysis savedAnalysis = analysisRepository.saveAndFlush(analysis);

        // 6. Tạo CV Snapshot.
        // Snapshot lưu bản sao nội dung CV tại thời điểm phân tích.
        CvSnapshot cvSnapshot = new CvSnapshot(
                savedAnalysis,
                cv.getExtractionStatus()
        );

        cvSnapshot.initializeExtractedContent(
                cv.getExtractedText(),
                cv.getPageCount()
        );

        cvSnapshotRepository.save(cvSnapshot);

        // 7. Tạo JD Snapshot.
        // JD được lưu theo từng Analysis, không tạo thư viện JD riêng.
        JdSnapshot jdSnapshot = new JdSnapshot(
                savedAnalysis,
                request.jobTitle(),
                request.jdContent()
        );

        jdSnapshotRepository.save(jdSnapshot);

        // 8. Khởi tạo 7 task xử lý.
        // Không tạo PDF_EXTRACTION vì CV đã được trích xuất
        // trong quá trình tải CV lên hệ thống.
        List<AnalysisTask> tasks = List.of(
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.CV_STATISTICS
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.SKILL_MATCHING
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.SEMANTIC_MATCHING
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.CONTEXT_CLASSIFICATION
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.ATS_EVALUATION
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.SCORE_CALCULATION
                ),
                new AnalysisTask(
                        savedAnalysis,
                        AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
                )
        );

        analysisTaskRepository.saveAll(tasks);

        // 9. Phát sự kiện yêu cầu xử lý.
        // AnalysisEventListener chỉ nhận sự kiện AFTER_COMMIT.
        eventPublisher.publishEvent(
                new AnalysisRequestedEvent(savedAnalysis.getId())
        );

        // 10. Trả kết quả tiếp nhận yêu cầu.
        return new AnalysisCreateResponse(
                savedAnalysis.getId(),
                AnalysisStatus.PENDING.name(),
                "Yêu cầu phân tích đã được tiếp nhận.",
                savedAnalysis.getCreatedAt(),
                "/api/analyses/" + savedAnalysis.getId()
        );
    }

    /**
     * Kiểm tra CV có đủ điều kiện để phân tích hay không.
     */
    private void validateCv(Cv cv) {

        if (cv.getExtractionStatus() != CvExtractionStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "CV chưa được trích xuất nội dung thành công."
            );
        }

        if (cv.getExtractedText() == null
                || cv.getExtractedText().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Không tìm thấy nội dung văn bản trong CV."
            );
        }

        if (cv.getPageCount() == null || cv.getPageCount() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Thông tin số trang của CV không hợp lệ."
            );
        }
    }
}
