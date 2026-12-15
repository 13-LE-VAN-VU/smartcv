package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnalysisRecoveryService {

    private static final Logger log =
            LoggerFactory.getLogger(AnalysisRecoveryService.class);

    private final AnalysisRepository analysisRepository;
    private final AnalysisTaskRepository analysisTaskRepository;
    private final AnalysisTaskIntegrityService integrityService;

    public AnalysisRecoveryService(
            AnalysisRepository analysisRepository,
            AnalysisTaskRepository analysisTaskRepository,
            AnalysisTaskIntegrityService integrityService
    ) {
        this.analysisRepository = analysisRepository;
        this.analysisTaskRepository = analysisTaskRepository;
        this.integrityService = integrityService;
    }

    /**
     * Khôi phục một Analysis bị gián đoạn khi JVM dừng.
     *
     * Quy trình:
     * 1. Kiểm tra Analysis ID.
     * 2. Khóa Analysis bằng PESSIMISTIC_WRITE.
     * 3. Chỉ xử lý Analysis đang RUNNING.
     * 4. Kiểm tra cấu trúc đủ 7 Task bắt buộc.
     * 5. Nếu cấu trúc không hợp lệ: không thay đổi dữ liệu.
     * 6. Nếu hợp lệ: chuyển các Task RUNNING về PENDING.
     * 7. Chuyển Analysis RUNNING về PENDING.
     *
     * Toàn bộ thao tác thay đổi trạng thái nằm trong
     * cùng một transaction.
     *
     * @param analysisId ID của Analysis cần khôi phục.
     * @return true nếu khôi phục thành công;
     *         false nếu không tồn tại, không còn RUNNING
     *         hoặc cấu trúc Task không hợp lệ.
     */
    @Transactional
    public boolean recoverInterruptedAnalysis(Long analysisId) {

        validateAnalysisId(analysisId);

        // 1. Khóa Analysis để tránh nhiều transaction
        // cùng thực hiện Recovery trên một bản ghi.
        Analysis analysis = analysisRepository
                .findByIdWithLock(analysisId)
                .orElse(null);

        if (analysis == null) {

            log.warn(
                    "[ANALYSIS-RECOVERY] Analysis not found. "
                            + "analysisId={}",
                    analysisId
            );

            return false;
        }

        // 2. Chỉ phục hồi Analysis đang RUNNING.
        if (analysis.getStatus() != AnalysisStatus.RUNNING) {

            log.info(
                    "[ANALYSIS-RECOVERY] Skip recovery. "
                            + "analysisId={}, status={}",
                    analysisId,
                    analysis.getStatus()
            );

            return false;
        }

        // 3. Kiểm tra tính toàn vẹn của cấu trúc Task.
        //
        // Analysis hợp lệ phải có đúng 7 Task:
        // CV_STATISTICS
        // SKILL_MATCHING
        // SEMANTIC_MATCHING
        // CONTEXT_CLASSIFICATION
        // ATS_EVALUATION
        // SCORE_CALCULATION
        // CV_IMPROVEMENT_SUGGESTION
        //
        // PDF_EXTRACTION không thuộc Analysis pipeline.
        List<String> integrityIssues =
                integrityService.validateTaskStructure(analysisId);

        if (!integrityIssues.isEmpty()) {

            log.error(
                    "[ANALYSIS-RECOVERY] Recovery rejected because "
                            + "Analysis has an invalid Task structure. "
                            + "analysisId={}, issueCount={}",
                    analysisId,
                    integrityIssues.size()
            );

            for (String issue : integrityIssues) {

                log.error(
                        "[ANALYSIS-RECOVERY] Integrity issue. "
                                + "analysisId={}, issue={}",
                        analysisId,
                        issue
                );
            }

            // Không thay đổi Task hoặc Analysis.
            // Transaction kết thúc mà không có dữ liệu bị sửa.
            return false;
        }

        // 4. Lấy các Task đang RUNNING.
        List<AnalysisTask> runningTasks =
                analysisTaskRepository.findAllByAnalysis_IdAndStatus(
                        analysisId,
                        AnalysisTaskStatus.RUNNING
                );

        // 5. Chỉ khôi phục các Task RUNNING về PENDING.
        // Các Task COMPLETED, FAILED, SKIPPED... được giữ nguyên.
        for (AnalysisTask task : runningTasks) {

            task.recoverToPending();

            log.info(
                    "[ANALYSIS-RECOVERY] Task recovered. "
                            + "analysisId={}, taskId={}, taskType={}",
                    analysisId,
                    task.getId(),
                    task.getTaskType()
            );
        }

        // 6. Khôi phục Analysis về PENDING.
        analysis.recoverToPending();

        log.info(
                "[ANALYSIS-RECOVERY] Analysis recovered successfully. "
                        + "analysisId={}, recoveredTaskCount={}",
                analysisId,
                runningTasks.size()
        );

        return true;
    }

    /**
     * Kiểm tra Analysis ID.
     */
    private void validateAnalysisId(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {

            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }
    }
}
