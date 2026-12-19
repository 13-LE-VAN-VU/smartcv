package com.smartcv.analysis.service;

import com.smartcv.analysis.dto.AnalysisHistoryResponse;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AnalysisHistoryService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    private final AnalysisRepository analysisRepository;
    private final JdSnapshotRepository jdSnapshotRepository;

    public AnalysisHistoryService(
            AnalysisRepository analysisRepository,
            JdSnapshotRepository jdSnapshotRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.jdSnapshotRepository = jdSnapshotRepository;
    }

    /**
     * Lấy lịch sử phân tích của đúng người dùng đang đăng nhập.
     * Dùng phân trang để tránh tải toàn bộ lịch sử cùng lúc.
     */
    @Transactional(readOnly = true)
    public AnalysisHistoryResponse getHistory(
            Long userId,
            int page,
            int size
    ) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Không xác định được tài khoản hiện tại."
            );
        }

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Số trang không hợp lệ."
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Kích thước trang phải từ 1 đến " + MAX_PAGE_SIZE + "."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Analysis> analyses = analysisRepository
                .findAllByUser_IdOrderByCreatedAtDescIdDesc(userId, pageable);

        List<Long> analysisIds = analyses.getContent()
                .stream()
                .map(Analysis::getId)
                .toList();

        Map<Long, JdSnapshot> jdSnapshots = analysisIds.isEmpty()
                ? Map.of()
                : jdSnapshotRepository.findAllByAnalysis_IdIn(analysisIds)
                        .stream()
                        .collect(Collectors.toMap(
                                snapshot -> snapshot.getAnalysis().getId(),
                                Function.identity(),
                                (first, ignored) -> first
                        ));

        List<AnalysisHistoryResponse.AnalysisHistoryItem> items =
                analyses.getContent()
                        .stream()
                        .map(analysis -> toHistoryItem(
                                analysis,
                                jdSnapshots.get(analysis.getId())
                        ))
                        .toList();

        return new AnalysisHistoryResponse(
                items,
                analyses.getNumber(),
                analyses.getSize(),
                analyses.getTotalElements(),
                analyses.getTotalPages(),
                analyses.isFirst(),
                analyses.isLast()
        );
    }

    private AnalysisHistoryResponse.AnalysisHistoryItem toHistoryItem(
            Analysis analysis,
            JdSnapshot jdSnapshot
    ) {
        String cvFileName = analysis.getCv() == null
                ? null
                : analysis.getCv().getFileName();

        String jobTitle = jdSnapshot == null
                ? null
                : jdSnapshot.getJobTitle();

        return new AnalysisHistoryResponse.AnalysisHistoryItem(
                analysis.getId(),
                analysis.getStatus() == null
                        ? null
                        : analysis.getStatus().name(),
                analysis.getTotalScore(),
                analysis.getCreatedAt(),
                analysis.getCompletedAt(),
                cvFileName,
                jobTitle
        );
    }
}
