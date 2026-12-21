package com.smartcv.analysis.service;

import com.smartcv.analysis.dto.AnalysisDetailResponse;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.suggestion.AnalysisSuggestion;
import com.smartcv.persistence.entity.suggestion.SuggestionEvidence;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.suggestion.AnalysisSuggestionRepository;
import com.smartcv.suggestion.SuggestionEvidenceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AnalysisDetailService {

    private final AnalysisRepository analysisRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final JdSnapshotRepository jdSnapshotRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final AtsResultRepository atsResultRepository;
    private final AnalysisTaskRepository analysisTaskRepository;
    private final AnalysisSuggestionRepository suggestionRepository;
    private final SuggestionEvidenceRepository evidenceRepository;

    public AnalysisDetailService(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            AnalysisSkillRepository analysisSkillRepository,
            AtsResultRepository atsResultRepository,
            AnalysisTaskRepository analysisTaskRepository,
            AnalysisSuggestionRepository suggestionRepository,
            SuggestionEvidenceRepository evidenceRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.cvSnapshotRepository = cvSnapshotRepository;
        this.jdSnapshotRepository = jdSnapshotRepository;
        this.analysisSkillRepository = analysisSkillRepository;
        this.atsResultRepository = atsResultRepository;
        this.analysisTaskRepository = analysisTaskRepository;
        this.suggestionRepository = suggestionRepository;
        this.evidenceRepository = evidenceRepository;
    }

    /**
     * Chỉ đọc Analysis thuộc user đang đăng nhập.
     * Transaction read-only giữ các quan hệ LAZY trong lúc mapping DTO.
     */
    @Transactional(readOnly = true)
    public AnalysisDetailResponse getAnalysisDetail(
            Long analysisId,
            Long userId
    ) {
        Analysis analysis = analysisRepository
                .findByIdAndUser_Id(analysisId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy lượt phân tích."
                ));

        CvSnapshot cvSnapshot = cvSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElse(null);

        JdSnapshot jdSnapshot = jdSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElse(null);

        List<AnalysisSkill> analysisSkills =
                analysisSkillRepository
                        .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(analysisId);

        List<AnalysisTask> tasks =
                analysisTaskRepository
                        .findAllByAnalysis_IdOrderByIdAsc(analysisId);

        AnalysisTaskStatus semanticTaskStatus = tasks.stream()
                .filter(task -> task.getTaskType() == AnalysisTaskType.SEMANTIC_MATCHING)
                .map(AnalysisTask::getStatus)
                .findFirst()
                .orElse(null);

        AnalysisTaskStatus contextTaskStatus = tasks.stream()
                .filter(task -> task.getTaskType()
                        == AnalysisTaskType.CONTEXT_CLASSIFICATION)
                .map(AnalysisTask::getStatus)
                .findFirst()
                .orElse(null);

        boolean contextClassificationFinished =
                contextTaskStatus == AnalysisTaskStatus.COMPLETED
                        || contextTaskStatus == AnalysisTaskStatus.FAILED
                        || contextTaskStatus == AnalysisTaskStatus.SKIPPED
                        || contextTaskStatus == AnalysisTaskStatus.NOT_APPLICABLE;

        List<String> scoringWarnings = contextClassificationFinished
                ? analysisSkills.stream()
                        .filter(skill -> skill.getMatchStatus() == SkillMatchStatus.MATCHED
                                || skill.getMatchStatus() == SkillMatchStatus.RELATED)
                        .filter(skill -> skill.getContext() == SkillContext.UNKNOWN)
                        .map(AnalysisSkill::getSkillNameSnapshot)
                        .distinct()
                        .toList()
                : List.of();

        List<String> warnings = new java.util.ArrayList<>();

        if (semanticTaskStatus == AnalysisTaskStatus.FAILED) {
            warnings.add(
                    "Semantic Matching không hoàn thành; các kỹ năng chưa khớp "
                            + "không được bổ sung quan hệ ngữ nghĩa."
            );
        } else if (semanticTaskStatus == AnalysisTaskStatus.SKIPPED) {
            warnings.add(
                    "Semantic Matching bị bỏ qua do bước Skill Matching chưa hoàn thành."
            );
        }

        if (contextTaskStatus == AnalysisTaskStatus.FAILED
                || contextTaskStatus == AnalysisTaskStatus.SKIPPED) {
            String unknownNames = scoringWarnings.isEmpty()
                    ? ""
                    : " Kỹ năng chưa xác định ngữ cảnh: "
                            + String.join(", ", scoringWarnings) + ".";
            warnings.add(
                    "Context Classification không hoàn thành; các kỹ năng có ngữ cảnh "
                            + "UNKNOWN đóng góp 0 điểm." + unknownNames
            );
        } else if (contextTaskStatus == AnalysisTaskStatus.COMPLETED
                && !scoringWarnings.isEmpty()) {
            warnings.add(
                    "Chưa xác định được ngữ cảnh sử dụng cho: "
                            + String.join(", ", scoringWarnings)
                            + ". Các kỹ năng này đóng góp 0 điểm cho nhóm tương ứng."
            );
        }

        AnalysisDetailResponse.ScoreSummary scores =
                new AnalysisDetailResponse.ScoreSummary(
                        analysis.getTotalScore(),
                        analysis.getHardSkillScore(),
                        analysis.getRelatedSkillScore(),
                        analysis.getSoftSkillScore(),
                        analysis.getAtsScore(),
                        warnings
                );

        AnalysisDetailResponse.CvSummary cv = null;
        if (cvSnapshot != null) {
            cv = new AnalysisDetailResponse.CvSummary(
                    analysis.getCv() == null
                            ? null
                            : analysis.getCv().getFileName(),
                    nameOf(cvSnapshot.getExtractionStatus()),
                    cvSnapshot.getPageCount(),
                    cvSnapshot.getWordCount(),
                    cvSnapshot.getCharacterCount(),
                    cvSnapshot.getHasEmail(),
                    cvSnapshot.getHasPhone(),
                    nameOf(cvSnapshot.getCandidateProfile()),
                    nameOf(cvSnapshot.getProfileDetectionSource()),
                    cvSnapshot.getProfileDetectionReason()
            );
        }

        AnalysisDetailResponse.JdSummary job = jdSnapshot == null
                ? null
                : new AnalysisDetailResponse.JdSummary(
                jdSnapshot.getJobTitle(),
                jdSnapshot.getJdContent()
        );

        List<AnalysisDetailResponse.SkillResult> skills =
                analysisSkills.stream()
                        .map(this::toSkillResult)
                        .toList();

        List<AnalysisDetailResponse.AtsCriterion> atsResults =
                atsResultRepository
                        .findAllByAnalysis_IdOrderByCriterionCodeAsc(analysisId)
                        .stream()
                        .map(this::toAtsCriterion)
                        .toList();

        List<AnalysisDetailResponse.TaskSummary> taskSummaries =
                tasks.stream()
                        .map(this::toTaskSummary)
                        .toList();

        List<AnalysisDetailResponse.SuggestionSummary> suggestions =
                suggestionRepository
                        .findAllByAnalysis_IdOrderByCreatedAtDescIdDesc(analysisId)
                        .stream()
                        .map(this::toSuggestionSummary)
                        .toList();

        return new AnalysisDetailResponse(
                analysis.getId(),
                nameOf(analysis.getStatus()),
                scores,
                analysis.getCreatedAt(),
                analysis.getStartedAt(),
                analysis.getCompletedAt(),
                cv,
                job,
                skills,
                atsResults,
                taskSummaries,
                suggestions
        );
    }

    private AnalysisDetailResponse.SkillResult toSkillResult(
            AnalysisSkill skill
    ) {
        return new AnalysisDetailResponse.SkillResult(
                skill.getId(),
                skill.getSkillNameSnapshot(),
                nameOf(skill.getSkillTypeSnapshot()),
                nameOf(skill.getRequirement()),
                nameOf(skill.getContext()),
                nameOf(skill.getMatchStatus()),
                skill.getEvidenceText(),
                skill.getEvidenceLocation(),
                skill.getRelatedSkillName(),
                skill.getRelationReason()
        );
    }

    private AnalysisDetailResponse.AtsCriterion toAtsCriterion(
            AtsResult result
    ) {
        return new AnalysisDetailResponse.AtsCriterion(
                result.getCriterionCode(),
                result.getCriterionNameSnapshot(),
                nameOf(result.getResult()),
                result.getExplanation(),
                result.getRequired()
        );
    }

    private AnalysisDetailResponse.TaskSummary toTaskSummary(
            AnalysisTask task
    ) {
        return new AnalysisDetailResponse.TaskSummary(
                task.getId(),
                nameOf(task.getTaskType()),
                nameOf(task.getStatus()),
                task.getErrorCode(),
                task.getStartedAt(),
                task.getCompletedAt()
        );
    }

    private AnalysisDetailResponse.SuggestionSummary toSuggestionSummary(
            AnalysisSuggestion suggestion
    ) {
        List<AnalysisDetailResponse.SuggestionEvidenceSummary> evidences =
                evidenceRepository
                        .findAllBySuggestion_IdOrderByCreatedAtAscIdAsc(
                                suggestion.getId()
                        )
                        .stream()
                        .map(this::toEvidenceSummary)
                        .toList();

        return new AnalysisDetailResponse.SuggestionSummary(
                suggestion.getId(),
                nameOf(suggestion.getSuggestionType()),
                nameOf(suggestion.getSource()),
                suggestion.getContent(),
                nameOf(suggestion.getPriority()),
                suggestion.getCreatedAt(),
                evidences
        );
    }

    private AnalysisDetailResponse.SuggestionEvidenceSummary toEvidenceSummary(
            SuggestionEvidence evidence
    ) {
        return new AnalysisDetailResponse.SuggestionEvidenceSummary(
                evidence.getEvidenceText(),
                evidence.getEvidenceLocation(),
                nameOf(evidence.getEvidenceSource())
        );
    }

    private String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
