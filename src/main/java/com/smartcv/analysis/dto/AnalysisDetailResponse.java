package com.smartcv.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model dùng cho màn hình chi tiết một lượt phân tích.
 * Không chứa storagePath hoặc nội dung CV đã trích xuất nguyên văn.
 */
public record AnalysisDetailResponse(
        Long analysisId,
        String status,
        ScoreSummary scores,
        LocalDateTime createdAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        CvSummary cv,
        JdSummary job,
        List<SkillResult> skills,
        List<AtsCriterion> atsResults,
        List<TaskSummary> tasks,
        List<SuggestionSummary> suggestions
) {
    public record ScoreSummary(
            BigDecimal totalScore,
            BigDecimal hardSkillScore,
            BigDecimal relatedSkillScore,
            BigDecimal softSkillScore,
            BigDecimal atsScore,
            List<String> warnings
    ) {}

    public record CvSummary(
            String fileName,
            String extractionStatus,
            Integer pageCount,
            Integer wordCount,
            Integer characterCount,
            Boolean hasEmail,
            Boolean hasPhone,
            String candidateProfile,
            String profileDetectionSource,
            String profileDetectionReason
    ) {}

    public record JdSummary(
            String jobTitle,
            String jdContent
    ) {}

    public record SkillResult(
            Long id,
            String skillName,
            String skillType,
            String requirement,
            String context,
            String matchStatus,
            String evidenceText,
            String evidenceLocation,
            String relatedSkillName,
            String relationReason
    ) {}

    public record AtsCriterion(
            String criterionCode,
            String criterionName,
            String result,
            String explanation,
            Boolean required
    ) {}

    public record TaskSummary(
            Long taskId,
            String taskType,
            String status,
            String errorCode,
            LocalDateTime startedAt,
            LocalDateTime completedAt
    ) {}

    public record SuggestionSummary(
            Long id,
            String type,
            String source,
            String content,
            String priority,
            LocalDateTime createdAt,
            List<SuggestionEvidenceSummary> evidences
    ) {}

    public record SuggestionEvidenceSummary(
            String evidenceText,
            String evidenceLocation,
            String evidenceSource
    ) {}
}
