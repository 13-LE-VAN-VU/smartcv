package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkillDiscoveryRun;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

/**
 * Xóa một lượt phân tích thuộc người dùng hiện tại.
 *
 * Analysis được khóa trước khi kiểm tra trạng thái và Discovery Run.
 * Thứ tự khóa Analysis -> Discovery Run thống nhất với
 * SkillDiscoveryPersistenceService để giảm nguy cơ deadlock.
 */
@Service
public class AnalysisDeletionService {

    private final AnalysisRepository analysisRepository;
    private final AnalysisSkillDiscoveryRunRepository discoveryRunRepository;

    public AnalysisDeletionService(
            AnalysisRepository analysisRepository,
            AnalysisSkillDiscoveryRunRepository discoveryRunRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.discoveryRunRepository = discoveryRunRepository;
    }

    @Transactional
    public void deleteAnalysis(Long analysisId, Long userId) {
        if (analysisId == null || analysisId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Analysis ID không hợp lệ."
            );
        }

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Không xác định được tài khoản hiện tại."
            );
        }

        // Khóa Analysis để đồng bộ với Analysis Claim, Finalization
        // và Skill Discovery trước khi quyết định xóa.
        Analysis analysis = analysisRepository.findByIdWithLock(analysisId)
                .orElseThrow(() -> notFound());

        if (analysis.getUser() == null
                || !Objects.equals(analysis.getUser().getId(), userId)) {
            // Trả cùng 404 cho ID không tồn tại và ID của người khác.
            throw notFound();
        }

        AnalysisStatus status = analysis.getStatus();
        if (status == AnalysisStatus.PENDING
                || status == AnalysisStatus.RUNNING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể xóa lượt phân tích đang chờ hoặc đang xử lý."
            );
        }

        if (status != AnalysisStatus.COMPLETED
                && status != AnalysisStatus.PARTIAL
                && status != AnalysisStatus.FAILED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trạng thái lượt phân tích không hợp lệ để xóa."
            );
        }

        // Skill Discovery là tiến trình riêng. PENDING + startedAt != null
        // biểu thị worker đã bắt đầu xử lý, dù Analysis đã kết thúc.
        AnalysisSkillDiscoveryRun discoveryRun = discoveryRunRepository
                .findByAnalysisIdWithLock(analysisId)
                .orElse(null);

        if (discoveryRun != null
                && discoveryRun.getStatus() == SkillDiscoveryRunStatus.PENDING
                && discoveryRun.getStartedAt() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể xóa khi Skill Discovery vẫn đang xử lý."
            );
        }

        /*
         * File SQL hiện tại đã cấu hình ON DELETE CASCADE cho dữ liệu
         * phụ thuộc Analysis và ON DELETE SET NULL cho usage_logs.
         * CV gốc, ScoreConfig, Skill và DiscoveredSkill không bị xóa.
         */
        analysisRepository.delete(analysis);
        analysisRepository.flush();
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy lượt phân tích."
        );
    }
}
