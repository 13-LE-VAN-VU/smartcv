package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.suggestion.EvidenceSource;
import com.smartcv.persistence.entity.suggestion.SuggestionPriority;
import com.smartcv.persistence.entity.suggestion.SuggestionType;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.suggestion.CvImprovementSuggestionPersistenceService;
import com.smartcv.suggestion.CvImprovementSuggestionPersistenceService.SuggestionCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tạo gợi ý cải thiện CV từ kết quả phân tích đã được Backend xác minh.
 *
 * Java tạo SKILL_GAP theo dữ liệu AnalysisSkill và xác minh cụm kỹ năng
 * tồn tại trong JD Snapshot.
 *
 * AI chỉ đề xuất CV_CONTENT, CV_FORMAT và ATS_IMPROVEMENT.
 * Mọi bằng chứng AI trả về phải tồn tại nguyên văn trong CV hoặc JD Snapshot.
 */
@Component
public class CvImprovementSuggestionTaskHandler implements AnalysisTaskHandler {

    private static final Logger log =
            LoggerFactory.getLogger(CvImprovementSuggestionTaskHandler.class);

    private static final int MAX_AI_SUGGESTIONS = 10;
    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final int EVIDENCE_CONTEXT_LENGTH = 100;

    private static final Set<SuggestionType> AI_ALLOWED_TYPES = Set.of(
            SuggestionType.CV_CONTENT,
            SuggestionType.CV_FORMAT,
            SuggestionType.ATS_IMPROVEMENT
    );

    private final CvSnapshotRepository cvSnapshotRepository;
    private final JdSnapshotRepository jdSnapshotRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final AtsResultRepository atsResultRepository;
    private final CvImprovementSuggestionPersistenceService persistenceService;
    private final AiProvider aiProvider;
    private final ObjectMapper objectMapper;

    public CvImprovementSuggestionTaskHandler(
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            AnalysisSkillRepository analysisSkillRepository,
            AtsResultRepository atsResultRepository,
            CvImprovementSuggestionPersistenceService persistenceService,
            AiProvider aiProvider,
            ObjectMapper objectMapper
    ) {
        this.cvSnapshotRepository = Objects.requireNonNull(cvSnapshotRepository);
        this.jdSnapshotRepository = Objects.requireNonNull(jdSnapshotRepository);
        this.analysisSkillRepository = Objects.requireNonNull(analysisSkillRepository);
        this.atsResultRepository = Objects.requireNonNull(atsResultRepository);
        this.persistenceService = Objects.requireNonNull(persistenceService);
        this.aiProvider = Objects.requireNonNull(aiProvider);
        this.objectMapper = Objects.requireNonNull(objectMapper);
    }

    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION;
    }

    @Override
    public void execute(Long analysisId) {
        validateAnalysisId(analysisId);

        CvSnapshot cvSnapshot = cvSnapshotRepository.findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: " + analysisId));

        JdSnapshot jdSnapshot = jdSnapshotRepository.findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy JD Snapshot cho Analysis ID: " + analysisId));

        if (cvSnapshot.getExtractionStatus() != CvExtractionStatus.COMPLETED) {
            throw new IllegalStateException(
                    "CV chưa được trích xuất thành công nên không thể tạo gợi ý");
        }

        String cvText = requireText(
                cvSnapshot.getExtractedText(),
                "CV Snapshot không có nội dung để tạo gợi ý"
        );

        String jdText = requireText(
                jdSnapshot.getJdContent(),
                "JD Snapshot không có nội dung để tạo gợi ý"
        );

        List<AnalysisSkill> analysisSkills = analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(analysisId);

        List<AtsResult> atsResults = atsResultRepository
                .findAllByAnalysis_IdOrderByCriterionCodeAsc(analysisId);

        Map<Long, AnalysisSkill> skillsById = new HashMap<>();

        for (AnalysisSkill skill : analysisSkills) {
            if (skill.getId() != null) {
                skillsById.put(skill.getId(), skill);
            }
        }

        // Phase 1: Lưu gợi ý Java trước khi gọi AI.
        List<SuggestionCommand> javaSuggestions = new ArrayList<>();

        for (AnalysisSkill skill : analysisSkills) {
            if (skill.getMatchStatus() != SkillMatchStatus.MISSING) {
                continue;
            }

            String skillName = skill.getSkillNameSnapshot();
            String jdEvidence = findExactEvidence(jdText, skillName);

            if (jdEvidence == null) {
                continue;
            }

            String content = "Bổ sung kỹ năng " + skillName
                    + " vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; "
                    + "nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.";

            javaSuggestions.add(new SuggestionCommand(
                    skill.getId(),
                    SuggestionType.SKILL_GAP,
                    mapRequirementPriority(skill.getRequirement()),
                    content,
                    EvidenceSource.JD,
                    jdEvidence
            ));
        }

        // Transaction độc lập: không phụ thuộc kết quả gọi AI.
        persistenceService.saveJavaSuggestions(analysisId, javaSuggestions);

        // Phase 2: AI chỉ đóng vai trò bổ sung.
        // Lỗi từ Groq hoặc JSON không được làm mất gợi ý Java đã lưu.
        List<AiSuggestion> proposals;

        try {
            String prompt = buildPrompt(
                    cvText,
                    jdText,
                    analysisSkills,
                    atsResults
            );

            String response = aiProvider.generateText(prompt);
            proposals = parseResponse(response);

        } catch (RuntimeException exception) {
            log.warn(
                    "[CV-IMPROVEMENT] AI suggestions skipped: analysisId={}, reason={}",
                    analysisId,
                    exception.getMessage()
            );
            return;
        }

        // Phase 3: Kiểm tra kết quả AI trước khi lưu.
        List<SuggestionCommand> aiSuggestions = new ArrayList<>();
        Set<String> acceptedInResponse = new HashSet<>();

        for (AiSuggestion proposal : proposals) {
            if (aiSuggestions.size() >= MAX_AI_SUGGESTIONS) {
                break;
            }

            if (!AI_ALLOWED_TYPES.contains(proposal.suggestionType())) {
                continue;
            }

            if (proposal.content().length() > MAX_CONTENT_LENGTH) {
                continue;
            }

            if (proposal.analysisSkillId() != null
                    && !skillsById.containsKey(proposal.analysisSkillId())) {
                continue;
            }

            // Không yêu cầu thêm lại kỹ năng đã được xác nhận là MATCHED.
            // Vẫn cho phép đề xuất làm rõ bằng chứng sử dụng kỹ năng.
            if (isRedundantMatchedSkillSuggestion(proposal, skillsById)) {
                continue;
            }

            String sourceText = proposal.evidenceSource() == EvidenceSource.CV
                    ? cvText
                    : jdText;

            String verifiedEvidence = findExactEvidence(
                    sourceText,
                    proposal.evidenceText()
            );

            if (verifiedEvidence == null) {
                continue;
            }

            String key = buildDeduplicationKey(
                    proposal.analysisSkillId(),
                    proposal.suggestionType(),
                    proposal.content()
            );

            if (!acceptedInResponse.add(key)) {
                continue;
            }

            aiSuggestions.add(new SuggestionCommand(
                    proposal.analysisSkillId(),
                    proposal.suggestionType(),
                    proposal.priority(),
                    proposal.content(),
                    proposal.evidenceSource(),
                    verifiedEvidence
            ));
        }

        // Không đặt lệnh lưu AI trong catch lỗi gọi AI.
        // Lỗi database phải được chuyển cho AnalysisTaskExecutionService.
        if (!aiSuggestions.isEmpty()) {
            persistenceService.saveAiSuggestions(analysisId, aiSuggestions);
        }
    }

    private String buildPrompt(
            String cvText,
            String jdText,
            List<AnalysisSkill> skills,
            List<AtsResult> atsResults
    ) {
        List<Map<String, Object>> skillData = skills.stream()
                .map(skill -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("analysisSkillId", skill.getId());
                    item.put("skillName", skill.getSkillNameSnapshot());
                    item.put("skillType", skill.getSkillTypeSnapshot());
                    item.put("requirement", skill.getRequirement());
                    item.put("matchStatus", skill.getMatchStatus());
                    item.put("context", skill.getContext());
                    item.put("relatedSkillName", skill.getRelatedSkillName());
                    item.put("evidenceText", skill.getEvidenceText());
                    return item;
                })
                .toList();

        List<Map<String, Object>> atsData = atsResults.stream()
                .map(result -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("criterionCode", result.getCriterionCode());
                    item.put("criterionName", result.getCriterionNameSnapshot());
                    item.put("result", result.getResult());
                    item.put("explanation", result.getExplanation());
                    return item;
                })
                .toList();

        Map<String, Object> input = new HashMap<>();
        input.put("cvText", cvText);
        input.put("jdText", jdText);
        input.put("analysisSkills", skillData);
        input.put("atsResults", atsData);

        try {
            String json = objectMapper.writeValueAsString(input);

            return """
                    Bạn là trợ lý đề xuất cải thiện CV dựa trên dữ liệu phân tích.
                    Chỉ sử dụng dữ liệu được cung cấp. Không bịa đặt kỹ năng, kinh nghiệm,
                    thành tích, số liệu, chứng chỉ hoặc thông tin cá nhân.

                    NHIỆM VỤ:
                    Đưa ra tối đa 10 đề xuất cụ thể giúp CV rõ ràng, phù hợp JD và dễ đọc bởi ATS.
                    Chỉ đề xuất điều ứng viên có thể thực hiện trung thực; không khuyên thêm kỹ năng
                    hoặc kinh nghiệm nếu dữ liệu không chứng minh ứng viên thực sự có.

                    NGUYÊN TẮC TRÁNH GỢI Ý THỪA:
                    - Đọc toàn bộ CV trước khi đề xuất; không yêu cầu thêm hoặc liệt kê lại kỹ năng
                      đã xuất hiện rõ trong CV.
                    - Với kỹ năng đã MATCHED, không đề xuất thêm kỹ năng đó lần nữa.
                      Chỉ đề xuất làm rõ vai trò, nhiệm vụ hoặc bằng chứng sử dụng nếu CV còn mơ hồ.
                    - Nếu CV chủ yếu gồm học vấn và dự án học tập, không yêu cầu tạo mục
                      Professional Experience hoặc trình bày dự án như kinh nghiệm làm việc.
                    - Không yêu cầu thêm chứng chỉ, công nghệ hoặc thành tích khi CV/JD không
                      cung cấp căn cứ; không khuyên sao chép nguyên văn JD vào CV.
                    - Không lặp lại một vấn đề dưới nhiều cách diễn đạt. Nếu CV đã đáp ứng,
                      không cần tạo đề xuất chỉ để đủ số lượng.

                    LOẠI ĐỀ XUẤT ĐƯỢC PHÉP:
                    - CV_CONTENT: cải thiện cách diễn đạt hoặc cấu trúc nội dung CV.
                    - CV_FORMAT: cải thiện bố cục, tiêu đề mục, khả năng đọc và cấu trúc ATS.
                    - ATS_IMPROVEMENT: khắc phục vấn đề được thể hiện trong kết quả ATS.

                    Không tạo SKILL_GAP; Backend tự tạo loại này từ danh sách kỹ năng MISSING.

                    QUY TẮC:
                    - Mỗi đề xuất phải có bằng chứng nguyên văn lấy từ cvText hoặc jdText.
                    - evidenceText phải là một đoạn liên tục, không viết lại hoặc diễn giải.
                    - evidenceSource chỉ được là CV hoặc JD và phải chỉ đúng nguồn chứa đoạn trích.
                    - analysisSkillId phải là ID trong analysisSkills hoặc null nếu không gắn với kỹ năng.
                    - Không tự tạo analysisSkillId.
                    - Priority chỉ được HIGH, MEDIUM hoặc LOW.
                    - Suggestion type chỉ được CV_CONTENT, CV_FORMAT hoặc ATS_IMPROVEMENT.
                    - Nếu không có đề xuất đủ căn cứ, trả về mảng rỗng.

                    CHỈ TRẢ VỀ JSON HỢP LỆ, KHÔNG MARKDOWN:
                    {"suggestions":[{"suggestionType":"CV_CONTENT","content":"...",
                    "priority":"MEDIUM","analysisSkillId":null,
                    "evidenceSource":"CV","evidenceText":"đoạn trích nguyên văn"}]}

                    DỮ LIỆU:
                    """ + json;

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Không thể tạo dữ liệu JSON cho CV Improvement Suggestion",
                    exception
            );
        }
    }

    private List<AiSuggestion> parseResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new IllegalStateException(
                    "AI trả về phản hồi CV Improvement Suggestion rỗng");
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode suggestions = root == null ? null : root.get("suggestions");

            if (root == null || !root.isObject()
                    || suggestions == null || !suggestions.isArray()) {
                throw new IllegalStateException(
                        "AI trả về JSON không đúng cấu trúc CV Improvement Suggestion");
            }

            List<AiSuggestion> result = new ArrayList<>();

            for (JsonNode item : suggestions) {
                if (item == null || !item.isObject()) {
                    continue;
                }

                String typeValue = textualValue(item, "suggestionType");
                String content = textualValue(item, "content");
                String priorityValue = textualValue(item, "priority");
                String evidenceSourceValue = textualValue(item, "evidenceSource");
                String evidenceText = textualValue(item, "evidenceText");

                if (typeValue == null || content == null || priorityValue == null
                        || evidenceSourceValue == null || evidenceText == null) {
                    continue;
                }

                SuggestionType type;
                SuggestionPriority priority;
                EvidenceSource evidenceSource;

                try {
                    type = SuggestionType.valueOf(
                            typeValue.trim().toUpperCase(Locale.ROOT));

                    priority = SuggestionPriority.valueOf(
                            priorityValue.trim().toUpperCase(Locale.ROOT));

                    evidenceSource = EvidenceSource.valueOf(
                            evidenceSourceValue.trim().toUpperCase(Locale.ROOT));

                } catch (IllegalArgumentException invalidEnum) {
                    continue;
                }

                if (content.isBlank() || evidenceText.isBlank()) {
                    continue;
                }

                Long analysisSkillId = null;
                JsonNode idNode = item.get("analysisSkillId");

                if (idNode != null && !idNode.isNull()) {
                    if (!idNode.canConvertToLong() || idNode.asLong() <= 0) {
                        continue;
                    }
                    analysisSkillId = idNode.asLong();
                }

                result.add(new AiSuggestion(
                        type,
                        content.trim(),
                        priority,
                        analysisSkillId,
                        evidenceSource,
                        evidenceText.trim()
                ));
            }

            return result;

        } catch (IllegalStateException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Không thể phân tích JSON CV Improvement Suggestion từ AI",
                    exception
            );
        }
    }

    private String textualValue(JsonNode object, String field) {
        JsonNode value = object.get(field);
        return value != null && value.isTextual() ? value.asText() : null;
    }

    /**
     * Loại đề xuất yêu cầu thêm/liệt kê lại kỹ năng đã được Matching xác nhận.
     * Đề xuất làm rõ bằng chứng sử dụng kỹ năng vẫn được giữ lại.
     */
    private boolean isRedundantMatchedSkillSuggestion(
            AiSuggestion proposal,
            Map<Long, AnalysisSkill> skillsById
    ) {
        if (proposal.suggestionType() != SuggestionType.CV_CONTENT
                || proposal.analysisSkillId() == null) {
            return false;
        }

        AnalysisSkill skill = skillsById.get(proposal.analysisSkillId());

        if (skill == null || skill.getMatchStatus() != SkillMatchStatus.MATCHED) {
            return false;
        }

        String skillName = skill.getSkillNameSnapshot();

        if (skillName == null || skillName.isBlank()
                || findExactEvidence(proposal.content(), skillName) == null) {
            return false;
        }

        String content = proposal.content().toLowerCase(Locale.ROOT);

        boolean asksToAddAgain = content.contains("thêm")
                || content.contains("bổ sung")
                || content.contains("liệt kê")
                || content.contains("đưa vào")
                || Pattern.compile("\\\\b(add|include|list|mention)\\\\b")
                        .matcher(content)
                        .find();

        boolean improvesEvidence = content.contains("nêu rõ")
                || content.contains("làm rõ")
                || content.contains("mô tả")
                || content.contains("minh chứng")
                || content.contains("vai trò")
                || content.contains("nhiệm vụ")
                || content.contains("dự án")
                || content.contains("describe")
                || content.contains("clarify")
                || content.contains("highlight")
                || content.contains("evidence")
                || content.contains("project");

        return asksToAddAgain && !improvesEvidence;
    }

    /**
     * Trả về đoạn bằng chứng nguyên văn từ snapshot nếu cụm tìm kiếm
     * xuất hiện dưới dạng một cụm độc lập; nếu không trả null.
     */
    private String findExactEvidence(String source, String phrase) {
        if (source == null || source.isBlank()
                || phrase == null || phrase.isBlank()) {
            return null;
        }

        Pattern pattern = Pattern.compile(
                "(?<![\\p{L}\\p{N}_])" + Pattern.quote(phrase.trim())
                        + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );

        Matcher matcher = pattern.matcher(source);

        if (!matcher.find()) {
            return null;
        }

        int start = Math.max(0, matcher.start() - EVIDENCE_CONTEXT_LENGTH);
        int end = Math.min(source.length(),
                matcher.end() + EVIDENCE_CONTEXT_LENGTH);

        return source.substring(start, end).strip();
    }

    private SuggestionPriority mapRequirementPriority(
            SkillRequirement requirement
    ) {
        if (requirement == SkillRequirement.REQUIRED) {
            return SuggestionPriority.HIGH;
        }

        if (requirement == SkillRequirement.PREFERRED) {
            return SuggestionPriority.MEDIUM;
        }

        return SuggestionPriority.LOW;
    }

    private String buildDeduplicationKey(
            Long analysisSkillId,
            SuggestionType type,
            String content
    ) {
        String normalizedContent = content == null
                ? ""
                : content.trim().toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");

        return String.valueOf(analysisSkillId)
                + "|" + type
                + "|" + normalizedContent;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }

        return value;
    }

    private void validateAnalysisId(Long analysisId) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException("Analysis ID không hợp lệ");
        }
    }

    private record AiSuggestion(
            SuggestionType suggestionType,
            String content,
            SuggestionPriority priority,
            Long analysisSkillId,
            EvidenceSource evidenceSource,
            String evidenceText
    ) {
    }
}
