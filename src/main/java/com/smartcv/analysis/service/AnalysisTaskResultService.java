package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalysisTaskResultService {

    private final AnalysisTaskRepository analysisTaskRepository;

    public AnalysisTaskResultService(
            AnalysisTaskRepository analysisTaskRepository
    ) {
        this.analysisTaskRepository = analysisTaskRepository;
    }

    /**
     * Lấy trạng thái hiện tại của Task.
     *
     * Không thay đổi trạng thái Task.
     *
     * @param analysisId ID của Analysis
     * @param taskType Loại Task
     * @return Trạng thái hiện tại của Task
     */
    @Transactional(readOnly = true)
    public AnalysisTaskStatus getStatus(
            Long analysisId,
            AnalysisTaskType taskType
    ) {
        validateInput(analysisId, taskType);

        return analysisTaskRepository
                .findByAnalysis_IdAndTaskType(
                        analysisId,
                        taskType
                )
                .map(AnalysisTask::getStatus)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Task: analysisId="
                                + analysisId
                                + ", taskType="
                                + taskType
                ));
    }

    /**
     * Ghi nhận Task hoàn thành.
     * Chỉ Task RUNNING mới được chuyển sang COMPLETED.
     */
    @Transactional
    public boolean complete(
            Long analysisId,
            AnalysisTaskType taskType,
            String message
    ) {
        validateInput(analysisId, taskType);

        AnalysisTask task = findTaskWithLock(analysisId, taskType);

        if (task == null
                || task.getStatus() != AnalysisTaskStatus.RUNNING) {
            return false;
        }

        task.complete(message);

        return true;
    }

    /**
     * Ghi nhận Task thất bại.
     * Chỉ Task RUNNING mới được chuyển sang FAILED.
     */
    @Transactional
    public boolean fail(
            Long analysisId,
            AnalysisTaskType taskType,
            String errorCode,
            String message
    ) {
        validateInput(analysisId, taskType);
        validateErrorCode(errorCode);

        AnalysisTask task = findTaskWithLock(analysisId, taskType);

        if (task == null
                || task.getStatus() != AnalysisTaskStatus.RUNNING) {
            return false;
        }

        task.fail(errorCode, message);

        return true;
    }

    /**
     * Bỏ qua Task do không đáp ứng điều kiện phụ thuộc.
     * Chỉ Task PENDING mới được chuyển sang SKIPPED.
     */
    @Transactional
    public boolean skip(
            Long analysisId,
            AnalysisTaskType taskType,
            String message
    ) {
        validateInput(analysisId, taskType);

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Skip message không được để trống"
            );
        }

        AnalysisTask task = findTaskWithLock(analysisId, taskType);

        if (task == null
                || task.getStatus() != AnalysisTaskStatus.PENDING) {
            return false;
        }

        task.skip(message);

        return true;
    }

    /**
     * Tìm và khóa Task bằng PESSIMISTIC_WRITE.
     */
    private AnalysisTask findTaskWithLock(
            Long analysisId,
            AnalysisTaskType taskType
    ) {
        return analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )
                .orElse(null);
    }

    /**
     * Kiểm tra tham số đầu vào.
     */
    private void validateInput(
            Long analysisId,
            AnalysisTaskType taskType
    ) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }

        if (taskType == null) {
            throw new IllegalArgumentException(
                    "Task type không được null"
            );
        }
    }

    /**
     * Kiểm tra Error Code.
     */
    private void validateErrorCode(String errorCode) {
        if (errorCode == null || errorCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Error code không được để trống"
            );
        }

        if (errorCode.length() > 100) {
            throw new IllegalArgumentException(
                    "Error code không được vượt quá 100 ký tự"
            );
        }
    }
}
