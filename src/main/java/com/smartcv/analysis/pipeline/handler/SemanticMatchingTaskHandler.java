package com.smartcv.analysis.pipeline.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.ai.provider.AiProvider;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.entity.skill.SkillSynonym;
import com.smartcv.persistence.entity.skill.SkillRelationship;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import com.smartcv.persistence.repository.skill.SkillRelationshipRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phân tích quan hệ ngữ nghĩa giữa kỹ năng HARD còn thiếu trong JD
 * và kỹ năng HARD thực sự xuất hiện trong CV.
 *
 * Gemini chỉ đề xuất cặp kỹ năng. Backend chịu trách nhiệm xác minh
 * toàn bộ ID, trạng thái kỹ năng và bằng chứng xuất hiện trong CV.
 */
@Component
public class SemanticMatchingTaskHandler implements AnalysisTaskHandler {

    private static final int EVIDENCE_CONTEXT_LENGTH = 80;

    private static final Set<String> EXCLUDED_SYNONYMS = Set.of(
            "java enterprise edition",
            "java se",
            "version control"
    );

    private final AnalysisRepository analysisRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final JdSnapshotRepository jdSnapshotRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;
    private final SkillRelationshipRepository skillRelationshipRepository;
    private final AiProvider aiProvider;
    private final ObjectMapper objectMapper;

    public SemanticMatchingTaskHandler(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            AnalysisSkillRepository analysisSkillRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository,
            SkillRelationshipRepository skillRelationshipRepository,
            AiProvider aiProvider,
            ObjectMapper objectMapper
    ) {
        this.analysisRepository = Objects.requireNonNull(analysisRepository);
        this.cvSnapshotRepository = Objects.requireNonNull(cvSnapshotRepository);
        this.jdSnapshotRepository = Objects.requireNonNull(jdSnapshotRepository);
        this.analysisSkillRepository = Objects.requireNonNull(analysisSkillRepository);
        this.skillRepository = Objects.requireNonNull(skillRepository);
        this.skillSynonymRepository = Objects.requireNonNull(skillSynonymRepository);
        this.skillRelationshipRepository = Objects.requireNonNull(skillRelationshipRepository);
        this.aiProvider = Objects.requireNonNull(aiProvider);
        this.objectMapper = Objects.requireNonNull(objectMapper);
    }

    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.SEMANTIC_MATCHING;
    }

    @Override
    @Transactional
    public void execute(Long analysisId) {
        validateAnalysisId(analysisId);

        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis có ID: " + analysisId));

        CvSnapshot cvSnapshot = cvSnapshotRepository.findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: " + analysisId));

        JdSnapshot jdSnapshot = jdSnapshotRepository.findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy JD Snapshot cho Analysis ID: " + analysisId));

        String cvText = validateCv(cvSnapshot);
        String jdText = validateJd(jdSnapshot);

        List<AnalysisSkill> missingHardSkills = analysisSkillRepository
                .findAllByAnalysis_IdAndMatchStatus(
                        analysisId,
                        SkillMatchStatus.MISSING
                )
                .stream()
                .filter(skill -> skill.getSkillTypeSnapshot() == SkillType.HARD)
                .sorted(Comparator
                        .comparing(
                                AnalysisSkill::getSkillNameSnapshot,
                                String.CASE_INSENSITIVE_ORDER
                        )
                        .thenComparing(skill -> skill.getSkill().getId()))
                .toList();

        if (missingHardSkills.isEmpty()) {
            return;
        }

        List<Skill> activeHardSkills = skillRepository
                .findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE)
                .stream()
                .filter(skill -> skill.getType() == SkillType.HARD)
                .toList();

        Map<Long, List<String>> aliasesBySkillId = loadAliases(activeHardSkills);

        // Chỉ những kỹ năng ACTIVE được nhận diện trực tiếp trong CV
        // mới được phép trở thành kỹ năng liên quan.
        Map<Long, CvSkillEvidence> cvSkillEvidence = findCvSkillEvidence(
                cvText,
                activeHardSkills,
                aliasesBySkillId
        );

        if (cvSkillEvidence.isEmpty()) {
            return;
        }

        List<MissingSkillInput> missingInputs = missingHardSkills.stream()
                .map(skill -> new MissingSkillInput(
                        skill.getSkill().getId(),
                        skill.getSkillNameSnapshot(),
                        skill.getRequirement(),
                        extractSkillContext(
                                jdText,
                                aliasesBySkillId.getOrDefault(
                                        skill.getSkill().getId(),
                                        List.of(skill.getSkillNameSnapshot())
                                )
                        )
                ))
                .toList();

        // Loại kỹ năng JD đang thiếu khỏi tập ứng viên CV.
        Set<Long> missingSkillIds = new HashSet<>();
        missingInputs.forEach(input -> missingSkillIds.add(input.skillId()));

        List<CvSkillInput> cvInputs = cvSkillEvidence.values().stream()
                .filter(evidence -> !missingSkillIds.contains(evidence.skill().getId()))
                .sorted(Comparator
                        .comparing(
                                (CvSkillEvidence evidence) -> evidence.skill().getName(),
                                String.CASE_INSENSITIVE_ORDER
                        )
                        .thenComparing(evidence -> evidence.skill().getId()))
                .map(evidence -> new CvSkillInput(
                        evidence.skill().getId(),
                        evidence.skill().getName(),
                        evidence.evidenceText()
                ))
                .toList();

        if (cvInputs.isEmpty()) {
            return;
        }

        List<Long> requiredSkillIds = missingInputs.stream()
                .map(MissingSkillInput::skillId)
                .distinct()
                .toList();
        List<Long> candidateSkillIds = cvInputs.stream()
                .map(CvSkillInput::skillId)
                .distinct()
                .toList();

        List<SkillRelationship> approvedRelationships =
                skillRelationshipRepository
                        .findAllByRequiredSkill_IdInAndCandidateSkill_IdInAndStatusOrderByPriorityAscIdAsc(
                                requiredSkillIds,
                                candidateSkillIds,
                                SkillRelationshipStatus.ACTIVE
                        ).stream()
                        .filter(relationship -> requiredSkillIds.contains(relationship.getRequiredSkill().getId()))
                        .filter(relationship -> candidateSkillIds.contains(relationship.getCandidateSkill().getId()))
                        .filter(relationship -> relationship.getRequiredSkill().getStatus() == SkillStatus.ACTIVE
                                && relationship.getRequiredSkill().getType() == SkillType.HARD
                                && relationship.getCandidateSkill().getStatus() == SkillStatus.ACTIVE
                                && relationship.getCandidateSkill().getType() == SkillType.HARD)
                        .toList();

        if (approvedRelationships.isEmpty()) {
            return;
        }

        List<RelationshipInput> relationshipInputs = approvedRelationships.stream()
                .map(relationship -> new RelationshipInput(
                        relationship.getRequiredSkill().getId(),
                        relationship.getCandidateSkill().getId(),
                        relationship.getRelationshipType(),
                        relationship.getRationale(),
                        relationship.getPriority().intValue()
                ))
                .toList();

        String prompt = buildPrompt(missingInputs, cvInputs, relationshipInputs);
        String aiResponse = aiProvider.generateText(prompt);
        List<SemanticMatch> proposedMatches = parseResponse(aiResponse);

        Map<Long, AnalysisSkill> missingBySkillId = new HashMap<>();
        for (AnalysisSkill analysisSkill : missingHardSkills) {
            missingBySkillId.put(analysisSkill.getSkill().getId(), analysisSkill);
        }

        // Chỉ cho phép AI chọn các ứng viên thực sự có trong cvInputs.
        // Không dùng toàn bộ cvSkillEvidence vì tập này còn chứa kỹ năng JD đang MISSING.
        Set<Long> allowedRelatedSkillIds = cvInputs.stream()
                .map(CvSkillInput::skillId)
                .collect(java.util.stream.Collectors.toSet());

        Map<Long, CvSkillEvidence> evidenceBySkillId = new HashMap<>();
        for (CvSkillEvidence evidence : cvSkillEvidence.values()) {
            Long relatedSkillId = evidence.skill().getId();
            if (allowedRelatedSkillIds.contains(relatedSkillId)) {
                evidenceBySkillId.put(relatedSkillId, evidence);
            }
        }

        Map<String, SkillRelationship> approvedByPair = new HashMap<>();
        for (SkillRelationship relationship : approvedRelationships) {
            approvedByPair.put(
                    pairKey(relationship.getRequiredSkill().getId(),
                            relationship.getCandidateSkill().getId()),
                    relationship
            );
        }

        List<SemanticMatch> validatedProposals = proposedMatches.stream()
                .filter(proposal -> missingBySkillId.containsKey(proposal.missingSkillId()))
                .filter(proposal -> evidenceBySkillId.containsKey(proposal.relatedSkillId()))
                .filter(proposal -> approvedByPair.containsKey(
                        pairKey(proposal.missingSkillId(), proposal.relatedSkillId())))
                .sorted(Comparator
                        .comparingInt((SemanticMatch proposal) ->
                                approvedByPair.get(pairKey(
                                        proposal.missingSkillId(), proposal.relatedSkillId()
                                )).getPriority())
                        .thenComparing(SemanticMatch::missingSkillId)
                        .thenComparing(SemanticMatch::relatedSkillId))
                .toList();

        // Một kỹ năng CV có thể hỗ trợ nhiều kỹ năng JD.
        // Mỗi kỹ năng JD chỉ nhận tối đa một quan hệ để tránh cộng điểm trùng.
        Set<Long> updatedMissingSkillIds = new HashSet<>();
        List<AnalysisSkill> updatedSkills = new ArrayList<>();

        for (SemanticMatch proposal : validatedProposals) {
            AnalysisSkill missingSkill = missingBySkillId.get(proposal.missingSkillId());
            CvSkillEvidence relatedEvidence = evidenceBySkillId.get(proposal.relatedSkillId());
            SkillRelationship approved = approvedByPair.get(
                    pairKey(proposal.missingSkillId(), proposal.relatedSkillId())
            );

            if (missingSkill == null || relatedEvidence == null || approved == null) {
                continue;
            }
            if (updatedMissingSkillIds.contains(proposal.missingSkillId())) {
                continue;
            }

            // Rationale chuẩn lấy từ catalog đã được Admin duyệt, không dùng lời giải thích AI.
            missingSkill.updateSemanticMatchResult(
                    relatedEvidence.skill().getName(),
                    approved.getRationale(),
                    relatedEvidence.evidenceText(),
                    "CV"
            );

            updatedSkills.add(missingSkill);
            updatedMissingSkillIds.add(proposal.missingSkillId());
        }

        if (!updatedSkills.isEmpty()) {
            analysisSkillRepository.saveAll(updatedSkills);
        }
    }

    private void validateAnalysisId(Long analysisId) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException("Analysis ID phải lớn hơn 0");
        }
    }

    private String validateCv(CvSnapshot snapshot) {
        if (snapshot.getExtractionStatus() != CvExtractionStatus.COMPLETED) {
            throw new IllegalStateException("CV chưa được trích xuất thành công");
        }

        String text = snapshot.getExtractedText();
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Nội dung CV không được để trống");
        }
        return text;
    }

    private String validateJd(JdSnapshot snapshot) {
        String text = snapshot.getJdContent();
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("Nội dung JD không được để trống");
        }
        return text;
    }

    private Map<Long, List<String>> loadAliases(List<Skill> activeSkills) {
        Set<Long> activeIds = activeSkills.stream()
                .map(Skill::getId)
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        Map<Long, List<String>> aliases = new HashMap<>();
        for (Skill skill : activeSkills) {
            aliases.put(skill.getId(), new ArrayList<>(List.of(skill.getName())));
        }

        for (SkillSynonym synonym : skillSynonymRepository.findAll()) {
            if (synonym.getSkill() == null || synonym.getSkill().getId() == null) {
                continue;
            }

            Long skillId = synonym.getSkill().getId();
            String value = synonym.getSynonym();
            if (!activeIds.contains(skillId) || value == null || value.isBlank()) {
                continue;
            }

            if (EXCLUDED_SYNONYMS.contains(normalize(value))) {
                continue;
            }

            aliases.get(skillId).add(value.trim());
        }

        aliases.replaceAll((id, values) -> values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .distinct()
                .sorted(Comparator
                        .comparingInt(String::length)
                        .reversed()
                        .thenComparing(this::normalize)
                        .thenComparing(Comparator.naturalOrder()))
                .toList());

        return aliases;
    }

    private Map<Long, CvSkillEvidence> findCvSkillEvidence(
            String cvText,
            List<Skill> activeHardSkills,
            Map<Long, List<String>> aliasesBySkillId
    ) {
        Map<Long, CvSkillEvidence> result = new LinkedHashMap<>();

        for (Skill skill : activeHardSkills) {
            List<String> aliases = aliasesBySkillId.getOrDefault(
                    skill.getId(), List.of(skill.getName()));

            for (String alias : aliases) {
                Matcher matcher = buildSkillPattern(alias).matcher(cvText);
                if (!matcher.find()) {
                    continue;
                }

                int start = matcher.start();
                int end = matcher.end();
                int evidenceStart = Math.max(0, start - EVIDENCE_CONTEXT_LENGTH);
                int evidenceEnd = Math.min(cvText.length(), end + EVIDENCE_CONTEXT_LENGTH);
                String evidenceText = cvText.substring(evidenceStart, evidenceEnd).strip();

                result.put(skill.getId(), new CvSkillEvidence(skill, evidenceText));
                break;
            }
        }

        return result;
    }

    private String extractSkillContext(String text, List<String> aliases) {
        for (String alias : aliases) {
            Matcher matcher = buildSkillPattern(alias).matcher(text);
            if (matcher.find()) {
                int start = Math.max(0, matcher.start() - 180);
                int end = Math.min(text.length(), matcher.end() + 180);
                return text.substring(start, end).strip();
            }
        }
        return "Không trích xuất được ngữ cảnh JD cho kỹ năng này.";
    }

    private String buildPrompt(
            List<MissingSkillInput> missingSkills,
            List<CvSkillInput> cvSkills,
            List<RelationshipInput> approvedRelationships
    ) {
        try {
            String missingJson = objectMapper.writeValueAsString(missingSkills);
            String cvJson = objectMapper.writeValueAsString(cvSkills);
            String relationshipsJson = objectMapper.writeValueAsString(approvedRelationships);

            return """
                    Bạn là bộ phân tích quan hệ giữa kỹ năng trong tuyển dụng.
                    Chỉ sử dụng dữ liệu được cung cấp. Không suy diễn kỹ năng không có trong danh sách.

                    NHIỆM VỤ:
                    Với mỗi kỹ năng JD đang thiếu, rà soát các cặp trong approvedRelationships
                    và xác định tất cả cặp có candidate skill xuất hiện trong CV với bằng chứng phù hợp.
                    Không tự tạo cặp ngoài danh mục; không bỏ qua cặp hợp lệ chỉ để giới hạn một kết quả.
                    Backend sẽ chọn một cặp theo priority tăng dần, requiredSkillId tăng dần,
                    candidateSkillId tăng dần. Nếu không có cặp phù hợp, trả matches là mảng rỗng.

                    QUY TẮC:
                    - missingSkillId phải lấy từ danh sách missingSkills.
                    - relatedSkillId phải lấy từ danh sách cvSkills.
                    - Cặp (missingSkillId, relatedSkillId) bắt buộc tồn tại trong approvedRelationships.
                    - Chỉ đề xuất cặp quan hệ đã được Admin xác minh trong danh mục.
                    - cvSkills là các kỹ năng đã được Backend xác minh xuất hiện trực tiếp trong CV.
                    - Không tạo ID, tên kỹ năng, bằng chứng hoặc thông tin mới.
                    - Không đề xuất kỹ năng chỉ vì chúng cùng thuộc lĩnh vực CNTT.
                    - relationReason giải thích ngắn gọn mối quan hệ chuyên môn cụ thể.
                    - Không trả về kỹ năng trùng chính nó.
                    - Có thể đề xuất nhiều candidateSkillId cho cùng một missingSkillId nếu từng cặp đều có căn cứ.
                    - Nếu không có quan hệ phù hợp, trả matches là mảng rỗng.

                    ĐỊNH DẠNG ĐẦU RA:
                    Chỉ trả về JSON hợp lệ, không Markdown, không giải thích bên ngoài JSON:
                    {
                      "matches": [
                        {
                          "missingSkillId": 10,
                          "relatedSkillId": 15,
                          "relationReason": "Lý do cụ thể"
                        }
                      ]
                    }

                    missingSkills:
                    """ + missingJson + "\n\napprovedRelationships:\n" + relationshipsJson
                    + "\n\ncvSkills:\n" + cvJson;
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Không thể tạo dữ liệu JSON cho Semantic Matching.", exception);
        }
    }

    private List<SemanticMatch> parseResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new IllegalStateException("Gemini trả về phản hồi Semantic Matching rỗng.");
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            if (root == null || !root.isObject()
                    || !root.has("matches") || !root.get("matches").isArray()) {
                throw new IllegalStateException(
                        "Gemini Semantic Matching trả về JSON không đúng cấu trúc.");
            }

            List<SemanticMatch> matches = new ArrayList<>();
            for (JsonNode item : root.get("matches")) {
                if (!item.isObject()
                        || !item.has("missingSkillId")
                        || !item.get("missingSkillId").canConvertToLong()
                        || !item.has("relatedSkillId")
                        || !item.get("relatedSkillId").canConvertToLong()
                        || !item.has("relationReason")
                        || !item.get("relationReason").isTextual()) {
                    throw new IllegalStateException(
                            "Gemini Semantic Matching chứa phần tử không đúng cấu trúc.");
                }

                long missingId = item.get("missingSkillId").asLong();
                long relatedId = item.get("relatedSkillId").asLong();
                String reason = item.get("relationReason").asText();

                if (missingId <= 0 || relatedId <= 0 || reason.isBlank()) {
                    continue;
                }

                matches.add(new SemanticMatch(missingId, relatedId, reason));
            }
            return matches;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Không thể phân tích JSON phản hồi Semantic Matching từ Gemini.",
                    exception
            );
        }
    }

    private Pattern buildSkillPattern(String alias) {
        String[] tokens = alias.trim().split("\\s+");
        StringBuilder expression = new StringBuilder();

        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                expression.append("\\s+");
            }
            expression.append(Pattern.quote(tokens[i]));
        }

        String javaEditionExclusion = "";
        if (normalize(alias).equals("java")) {
            javaEditionExclusion = "(?!\\s+(?:SE|EE|Enterprise\\s+Edition)\\b)";
        }

        return Pattern.compile(
                "(?<![\\p{L}\\p{N}_])" + expression + javaEditionExclusion
                        + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );
    }

    private String pairKey(Long requiredSkillId, Long candidateSkillId) {
        return requiredSkillId + ":" + candidateSkillId;
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private record MissingSkillInput(
            Long skillId,
            String skillName,
            SkillRequirement requirement,
            String jdContext
    ) {}

    private record CvSkillInput(
            Long skillId,
            String skillName,
            String cvEvidence
    ) {}

    private record RelationshipInput(
            Long requiredSkillId,
            Long candidateSkillId,
            String relationshipType,
            String rationale,
            Integer priority
    ) {}

    private record CvSkillEvidence(Skill skill, String evidenceText) {}

    private record SemanticMatch(
            Long missingSkillId,
            Long relatedSkillId,
            String relationReason
    ) {}
}
