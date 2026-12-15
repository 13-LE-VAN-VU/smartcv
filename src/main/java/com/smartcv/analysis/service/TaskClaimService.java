package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskClaimService {

    private final AnalysisTaskRepository analysisTaskRepository;

    public TaskClaimService(
            AnalysisTaskRepository analysisTaskRepository
    ) {
        this.analysisTaskRepository = analysisTaskRepository;
    }

    /**
     * Nhận quyền xử lý một Task.
     *
     * Chỉ Task đang PENDING mới được chuyển sang RUNNING.
     *
     * @param analysisId ID của Analysis
     * @param taskType   Loại Task cần nhận
     * @return true nếu nhận quyền xử lý thành công,
     *         false nếu Task không tồn tại hoặc không còn PENDING
     */
    @Transactional
    public boolean claim(Long analysisId, AnalysisTaskType taskType) {

        // Kiểm tra đầu vào.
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

        // Tìm và khóa Task trong transaction hiện tại.
        AnalysisTask task = analysisTaskRepository
                .findByAnalysisIdAndTaskTypeWithLock(
                        analysisId,
                        taskType
                )
                .orElse(null);

        // Không tìm thấy Task.
        if (task == null) {
            return false;
        }

        // Chỉ nhận Task đang PENDING.
        if (task.getStatus() != AnalysisTaskStatus.PENDING) {
            return false;
        }

        // Chuyển Task sang RUNNING.
        task.start();

        // JPA tự cập nhật entity khi transaction commit.
        return true;
    }
}
