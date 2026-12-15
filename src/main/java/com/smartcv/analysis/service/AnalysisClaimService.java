package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalysisClaimService {

    private final AnalysisRepository analysisRepository;

    public AnalysisClaimService(
            AnalysisRepository analysisRepository
    ) {
        this.analysisRepository = analysisRepository;
    }

    /**
     * Nhận quyền xử lý một Analysis.
     *
     * Chỉ Analysis có trạng thái PENDING mới được chuyển
     * sang RUNNING.
     *
     * PESSIMISTIC_WRITE giúp ngăn nhiều luồng đồng thời
     * nhận xử lý cùng một Analysis.
     *
     * @param analysisId ID của lượt phân tích.
     * @return true nếu nhận xử lý thành công,
     *         false nếu không tìm thấy hoặc không còn PENDING.
     */
    @Transactional
    public boolean claim(Long analysisId) {

        // 1. Kiểm tra ID đầu vào.
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }

        // 2. Tìm và khóa bản ghi Analysis trong transaction.
        Analysis analysis = analysisRepository
                .findByIdWithLock(analysisId)
                .orElse(null);

        // 3. Không tìm thấy Analysis.
        if (analysis == null) {
            return false;
        }

        // 4. Chỉ nhận Analysis đang PENDING.
        if (analysis.getStatus() != AnalysisStatus.PENDING) {
            return false;
        }

        // 5. Chuyển trạng thái PENDING -> RUNNING.
        analysis.start();

        // Entity đang được quản lý bởi Persistence Context.
        // Hibernate sẽ tự cập nhật khi transaction commit.

        return true;
    }
}
