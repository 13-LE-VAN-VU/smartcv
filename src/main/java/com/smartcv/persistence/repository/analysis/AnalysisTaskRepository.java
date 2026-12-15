package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnalysisTaskRepository
        extends JpaRepository<AnalysisTask, Long> {

    // Lấy toàn bộ task của một Analysis.
    List<AnalysisTask> findAllByAnalysis_IdOrderByIdAsc(
            Long analysisId
    );

    // Tìm task theo Analysis và loại task.
    Optional<AnalysisTask> findByAnalysis_IdAndTaskType(
            Long analysisId,
            AnalysisTaskType taskType
    );

    // Kiểm tra Analysis đã có task thuộc loại này chưa.
    boolean existsByAnalysis_IdAndTaskType(
            Long analysisId,
            AnalysisTaskType taskType
    );

    // Đếm task theo trạng thái của một Analysis.
    long countByAnalysis_IdAndStatus(
            Long analysisId,
            AnalysisTaskStatus status
    );

    // Lấy task theo trạng thái.
    List<AnalysisTask> findAllByAnalysis_IdAndStatus(
            Long analysisId,
            AnalysisTaskStatus status
    );

    /**
     * Tìm và khóa một Task theo Analysis ID và Task Type.
     *
     * PESSIMISTIC_WRITE ngăn nhiều transaction đồng thời
     * nhận quyền xử lý cùng một Task.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM AnalysisTask t
            WHERE t.analysis.id = :analysisId
              AND t.taskType = :taskType
            """)
    Optional<AnalysisTask> findByAnalysisIdAndTaskTypeWithLock(
            @Param("analysisId") Long analysisId,
            @Param("taskType") AnalysisTaskType taskType
    );
}
