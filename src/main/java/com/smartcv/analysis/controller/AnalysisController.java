package com.smartcv.analysis.controller;

import com.smartcv.analysis.dto.AnalysisCreateRequest;
import com.smartcv.analysis.dto.AnalysisCreateResponse;
import com.smartcv.analysis.dto.AnalysisDetailResponse;
import com.smartcv.analysis.dto.AnalysisHistoryResponse;
import com.smartcv.analysis.service.AnalysisDeletionService;
import com.smartcv.analysis.service.AnalysisDetailService;
import com.smartcv.analysis.service.AnalysisHistoryService;
import com.smartcv.analysis.service.AnalysisService;
import com.smartcv.security.CustomUserDetails;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analyses")
public class AnalysisController {

    private final AnalysisService analysisService;
    private final AnalysisDetailService analysisDetailService;
    private final AnalysisHistoryService analysisHistoryService;
    private final AnalysisDeletionService analysisDeletionService;

    public AnalysisController(
            AnalysisService analysisService,
            AnalysisDetailService analysisDetailService,
            AnalysisHistoryService analysisHistoryService,
            AnalysisDeletionService analysisDeletionService
    ) {
        this.analysisService = analysisService;
        this.analysisDetailService = analysisDetailService;
        this.analysisHistoryService = analysisHistoryService;
        this.analysisDeletionService = analysisDeletionService;
    }

    /**
     * Lấy lịch sử phân tích của người dùng hiện tại, có phân trang.
     * User ID luôn lấy từ principal, không nhận từ client.
     */
    @GetMapping
    public ResponseEntity<AnalysisHistoryResponse> getAnalysisHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(
                analysisHistoryService.getHistory(
                        userDetails.getUserId(),
                        page,
                        size
                )
        );
    }

    /**
     * Xóa một lượt phân tích thuộc người dùng hiện tại.
     * Các trạng thái đang xử lý được bảo vệ ở tầng Service.
     */
    @DeleteMapping("/{analysisId}")
    public ResponseEntity<Void> deleteAnalysis(
            @PathVariable Long analysisId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        analysisDeletionService.deleteAnalysis(
                analysisId,
                userDetails.getUserId()
        );

        return ResponseEntity.noContent().build();
    }

    /**
     * Lấy chi tiết một lượt phân tích thuộc người dùng đang đăng nhập.
     */
    @GetMapping("/{analysisId}")
    public ResponseEntity<AnalysisDetailResponse> getAnalysisDetail(
            @PathVariable Long analysisId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        AnalysisDetailResponse response = analysisDetailService.getAnalysisDetail(
                analysisId,
                userDetails.getUserId()
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Tạo yêu cầu phân tích CV.
     *
     * User ID được lấy từ tài khoản đã xác thực,
     * không nhận từ dữ liệu do client gửi lên.
     *
     * HTTP 202 Accepted: Hệ thống đã tiếp nhận yêu cầu,
     * quá trình phân tích sẽ được xử lý bất đồng bộ.
     */
    @PostMapping
    public ResponseEntity<AnalysisCreateResponse> createAnalysis(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AnalysisCreateRequest request
    ) {

        AnalysisCreateResponse response =
                analysisService.createAnalysis(
                        userDetails.getUserId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(response);
    }
}
