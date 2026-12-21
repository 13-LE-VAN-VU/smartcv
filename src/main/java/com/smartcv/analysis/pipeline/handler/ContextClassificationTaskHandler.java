package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.skill.SkillNameNormalizer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.Locale;

/**
 * Phân loại ngữ cảnh sử dụng kỹ năng trong CV.
 * Gemini chỉ phân loại trên bằng chứng do Backend cung cấp;
 * Backend xác minh AnalysisSkill ID, MatchStatus và bằng chứng trước khi lưu.
 */
@Component
public class ContextClassificationTaskHandler implements AnalysisTaskHandler {

    /*
     * "Communication" is a soft skill and must not be marked USED merely
     * because an unrelated project action appears in the same evidence.
     * Require an explicit communication behavior.
     */
    private static final Pattern COMMUNICATION_USAGE_PATTERN = Pattern.compile(
            "\\b(communicated|presented|explained|discussed|reported|documented|"
                    + "facilitated|negotiated|interviewed|briefed|shared|informed|liaised)\\b"
                    + "|\\b(?:wrote|authored)\\s+(?:technical\\s+)?"
                    + "(?:documentation|reports|guides|specifications|emails|proposals|articles)\\b"
                    + "|giao\\s+tiếp|trình\\s+bày|trao\\s+đổi|thảo\\s+luận|"
                    + "báo\\s+cáo|viết\\s+tài\\s+liệu",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private final AnalysisRepository analysisRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final AiProvider aiProvider;
    private final ObjectMapper objectMapper;

    public ContextClassificationTaskHandler(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            AnalysisSkillRepository analysisSkillRepository,
            AiProvider aiProvider,
            ObjectMapper objectMapper
    ) {
        this.analysisRepository = Objects.requireNonNull(analysisRepository);
        this.cvSnapshotRepository = Objects.requireNonNull(cvSnapshotRepository);
        this.analysisSkillRepository = Objects.requireNonNull(analysisSkillRepository);
        this.aiProvider = Objects.requireNonNull(aiProvider);
        this.objectMapper = Objects.requireNonNull(objectMapper);
    }

    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.CONTEXT_CLASSIFICATION;
    }

    @Override
    @Transactional
    public void execute(Long analysisId) {
        validateAnalysisId(analysisId);

        analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis có ID: " + analysisId));

        CvSnapshot cvSnapshot = cvSnapshotRepository.findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: " + analysisId));

        String cvText = validateCv(cvSnapshot);
        List<AnalysisSkill> analysisSkills = analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(analysisId)
                .stream()
                .sorted(Comparator
                        .comparing(
                                AnalysisSkill::getSkillNameSnapshot,
                                String.CASE_INSENSITIVE_ORDER
                        )
                        .thenComparing(skill -> skill.getSkill().getId()))
                .toList();

        List<AnalysisSkill> eligibleSkills = new ArrayList<>();
        List<AnalysisSkill> changedSkills = new ArrayList<>();

        for (AnalysisSkill skill : analysisSkills) {
            if (skill.getMatchStatus() == SkillMatchStatus.MISSING) {
                // Không có bằng chứng kỹ năng trong CV: không được suy luận Context.
                if (skill.getContext() != SkillContext.UNKNOWN) {
                    skill.updateContext(SkillContext.UNKNOWN);
                    changedSkills.add(skill);
                }
                continue;
            }

            if (skill.getMatchStatus() != SkillMatchStatus.MATCHED
                    && skill.getMatchStatus() != SkillMatchStatus.RELATED) {
                continue;
            }

            String evidence = skill.getEvidenceText();
            // Chỉ gửi AI các bằng chứng không rỗng và thực sự thuộc CV Snapshot.
            if (evidence == null || evidence.isBlank() || !cvText.contains(evidence)) {
                if (skill.getContext() != SkillContext.UNKNOWN) {
                    skill.updateContext(SkillContext.UNKNOWN);
                    changedSkills.add(skill);
                }
                continue;
            }

            eligibleSkills.add(skill);
        }

        if (eligibleSkills.isEmpty()) {
            if (!changedSkills.isEmpty()) {
                analysisSkillRepository.saveAll(changedSkills);
            }
            return;
        }

        String prompt = buildPrompt(eligibleSkills);
        String response = aiProvider.generateText(prompt);
        Map<Long, SkillContext> proposedContexts = parseResponse(response);

        Map<Long, AnalysisSkill> eligibleById = new HashMap<>();
        for (AnalysisSkill skill : eligibleSkills) {
            eligibleById.put(skill.getSkill().getId(), skill);
        }

        // Không chấp nhận ID ngoài tập ứng viên hoặc phản hồi một phần.
        List<Long> unexpectedClassificationIds = proposedContexts.keySet().stream()
                .filter(id -> !eligibleById.containsKey(id))
                .sorted()
                .toList();
        if (!unexpectedClassificationIds.isEmpty()) {
            throw new IllegalStateException(
                    "Context Classification chứa Skill ID ngoài tập ứng viên: "
                            + unexpectedClassificationIds
            );
        }

        // Mọi kỹ năng đủ điều kiện phải có đúng một kết quả phân loại.
        List<Long> missingClassificationIds = eligibleById.keySet().stream()
                .filter(id -> !proposedContexts.containsKey(id))
                .sorted()
                .toList();

        if (!missingClassificationIds.isEmpty()) {
            throw new IllegalStateException(
                    "Context Classification không đầy đủ. Thiếu kết quả cho Skill ID: "
                            + missingClassificationIds
            );
        }

        for (Map.Entry<Long, SkillContext> proposal : proposedContexts.entrySet()) {
            AnalysisSkill skill = eligibleById.get(proposal.getKey());
            if (skill == null) {
                // Không chấp nhận ID do AI tự tạo hoặc không thuộc Analysis hiện tại.
                continue;
            }

            SkillContext context = proposal.getValue();

            // Backend guardrail: an unrelated action such as "developed an API"
            // does not prove Communication was used. A direct communication
            // behavior must be present in the exact CV evidence.
            if (context == SkillContext.USED
                    && isCommunicationSkill(skill)
                    && !COMMUNICATION_USAGE_PATTERN.matcher(
                            skill.getEvidenceText()
                    ).find()) {
                context = SkillContext.MENTIONED;
            }

            if (skill.getContext() != context) {
                skill.updateContext(context);
                changedSkills.add(skill);
            }
        }

        if (!changedSkills.isEmpty()) {
            analysisSkillRepository.saveAll(changedSkills.stream().distinct().toList());
        }
    }

    private boolean isCommunicationSkill(AnalysisSkill skill) {
        String normalizedName =
                SkillNameNormalizer.normalize(skill.getSkillNameSnapshot());
        return skill.getSkillTypeSnapshot() == SkillType.SOFT
                && normalizedName != null
                && normalizedName.contains("communication");
    }

    private String buildPrompt(List<AnalysisSkill> skills) {
        List<Map<String, Object>> evidenceItems = skills.stream()
                .map(skill -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("skillId", skill.getSkill().getId());
                    item.put("skillName", skill.getSkillNameSnapshot());
                    item.put("matchStatus", skill.getMatchStatus().name());
                    item.put("relatedSkillName", skill.getRelatedSkillName());
                    item.put("relationReason", skill.getRelationReason());
                    item.put("evidence", skill.getEvidenceText());
                    return item;
                })
                .toList();

        try {
            String evidenceJson = objectMapper.writeValueAsString(evidenceItems);
            return """
                    Bạn là bộ phân loại ngữ cảnh kỹ năng trong CV.
                    Chỉ sử dụng bằng chứng được cung cấp. Không suy đoán thông tin không có trong bằng chứng.

                    Quy tắc phân loại:
                    - USED: bằng chứng thể hiện ứng viên đã áp dụng kỹ năng trong công việc, dự án hoặc nhiệm vụ thực tế.
                    - MENTIONED: kỹ năng chỉ được liệt kê hoặc đề cập, không thể hiện việc áp dụng.
                    - LEARNING: bằng chứng thể hiện ứng viên đang học, đào tạo hoặc tìm hiểu kỹ năng.
                    - UNKNOWN: bằng chứng không đủ để kết luận.

                    Lưu ý:
                    - MATCHED là kỹ năng khớp trực tiếp; RELATED là kỹ năng liên quan được Backend xác minh.
                    - Với RELATED, relatedSkillName là kỹ năng thực tế được tìm thấy trong CV; relationReason chỉ giải thích mối liên hệ với kỹ năng JD.
                    - Khi phân loại RELATED, hãy đánh giá hành vi/mức độ sử dụng của relatedSkillName dựa trên chính evidence, không phân loại theo tên kỹ năng JD và không mặc định RELATED là USED.
                    - Nếu evidence chỉ liệt kê relatedSkillName thì chọn MENTIONED; nếu mô tả đang học/tìm hiểu thì chọn LEARNING.
                    - Nếu evidence có cả nội dung liệt kê kỹ năng và câu mô tả hành động cụ thể,
                      ưu tiên đánh giá câu mô tả hành động; không hạ xuống MENTIONED chỉ vì kỹ năng
                      cũng xuất hiện trong danh sách kỹ năng.
                    - Các động từ như developed, implemented, built, used, designed, integrated,
                      tested hoặc triển khai/xây dựng/kiểm thử là tín hiệu tham khảo; phải xác định
                      hành động đó có áp dụng đúng kỹ năng đang phân loại hay không.
                    - Chỉ chọn USED khi evidence thể hiện rõ ứng viên đã áp dụng relatedSkillName trong một công việc, dự án hoặc nhiệm vụ cụ thể.
                    - Việc evidence nằm trong phần Projects hoặc có nhắc đến một dự án, tự nó chưa đủ để kết luận USED.
                    - Với Communication, chỉ chọn USED khi evidence thể hiện hành vi giao tiếp cụ thể
                      như communicated, presented, explained, discussed, reported hoặc documented;
                      không suy luận từ một hành động kỹ thuật không liên quan.
                    - Nếu evidence không thể hiện rõ ngữ cảnh sử dụng, chọn UNKNOWN; không cố tạo ra kết luận để tránh UNKNOWN.
                    - Không thay đổi Match Status và không tự tạo kỹ năng.
                    - Mỗi skillId chỉ được trả về tối đa một lần.
                    - Chỉ trả về JSON hợp lệ, không Markdown, theo cấu trúc:
                      {"classifications":[{"skillId":1,"context":"USED","reason":"..."}]}
                    - reason phải giải thích ngắn gọn dựa trên từ/cụm từ cụ thể trong evidence; với RELATED phải nêu rõ bằng chứng nói gì về relatedSkillName. Nếu không đủ căn cứ, chọn UNKNOWN.

                    Dữ liệu:
                    """ + evidenceJson;
        } catch (Exception exception) {
            throw new IllegalStateException("Không thể tạo dữ liệu JSON cho Context Classification", exception);
        }
    }

    private Map<Long, SkillContext> parseResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new IllegalStateException("Gemini trả về phản hồi Context Classification rỗng");
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode classifications = root == null ? null : root.get("classifications");
            if (classifications == null || !classifications.isArray()) {
                throw new IllegalStateException(
                        "Gemini trả về JSON không đúng cấu trúc Context Classification");
            }

            Map<Long, SkillContext> result = new HashMap<>();
            for (JsonNode item : classifications) {
                if (item == null || !item.isObject()) {
                    throw new IllegalStateException(
                            "Context Classification chứa phần tử không hợp lệ"
                    );
                }

                JsonNode idNode = item.get("skillId");
                JsonNode contextNode = item.get("context");
                JsonNode reasonNode = item.get("reason");
                if (idNode == null || !idNode.canConvertToLong()
                        || contextNode == null || !contextNode.isTextual()
                        || reasonNode == null || !reasonNode.isTextual()
                        || reasonNode.asText().isBlank()) {
                    throw new IllegalStateException(
                            "Context Classification chứa trường dữ liệu không hợp lệ"
                    );
                }

                long id = idNode.asLong();
                if (id <= 0) {
                    throw new IllegalStateException("Skill ID trong Context Classification không hợp lệ");
                }

                SkillContext context;
                try {
                    context = SkillContext.valueOf(
                            contextNode.asText().trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    throw new IllegalStateException(
                            "Context Classification chứa giá trị context không hợp lệ",
                            exception
                    );
                }

                if (result.putIfAbsent(id, context) != null) {
                    throw new IllegalStateException(
                            "Context Classification trả về Skill ID trùng lặp: " + id
                    );
                }
            }
            return result;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Gemini trả về JSON không hợp lệ cho Context Classification", exception);
        }
    }

    private String validateCv(CvSnapshot snapshot) {
        if (snapshot.getExtractionStatus() != CvExtractionStatus.COMPLETED) {
            throw new IllegalStateException("CV chưa được trích xuất thành công");
        }
        String text = snapshot.getExtractedText();
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("CV Snapshot không có nội dung để phân loại Context");
        }
        return text;
    }

    private void validateAnalysisId(Long analysisId) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException("Analysis ID phải lớn hơn 0");
        }
    }
}
