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
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import com.smartcv.skill.SkillNameNormalizer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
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

    private static final int MAX_EVIDENCE_LINE_LENGTH = 1200;

    private static final Pattern USAGE_ACTION_PATTERN = Pattern.compile(
            "\\b(developed|implemented|built|created|designed|used|applied|integrated|"
                    + "tested|deployed|maintained|configured|wrote|debugged|programmed|"
                    + "automated|optimized|managed|documented)\\b"
                    + "|đã\\s+(sử\\s+dụng|xây\\s+dựng|phát\\s+triển|triển\\s+khai|"
                    + "thiết\\s+kế|tích\\s+hợp|kiểm\\s+thử|viết|vận\\s+dụng)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern PRACTICAL_CONTEXT_PATTERN = Pattern.compile(
            "\\b(project|application|system|api|module|feature|service|website|task)\\b"
                    + "|dự\\s+án|ứng\\s+dụng|hệ\\s+thống|chức\\s+năng",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern SKILL_LIST_CONTEXT_PATTERN = Pattern.compile(
            "\\b(technical\\s+skills|core\\s+skills|skills|competencies|"
                    + "technologies|tools|programming\\s+languages)\\b"
                    + "|kỹ\\s+năng|công\\s+nghệ",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Set<String> PROJECT_EXPERIENCE_HEADINGS = Set.of(
            "project", "projects", "academic projects", "personal projects",
            "selected projects", "project experience", "portfolio",
            "experience", "work experience", "professional experience",
            "internship", "internships"
    );

    private static final Set<String> SKILL_SECTION_HEADINGS = Set.of(
            "skills", "technical skills", "core skills", "key skills",
            "competencies", "core competencies", "technical competencies",
            "skills and expertise", "skills & expertise", "technologies",
            "tools and technologies", "tools & technologies",
            "programming skills", "technical proficiencies"
    );

    private static final Set<String> CV_SECTION_HEADINGS = Set.of(
            "professional summary", "summary", "profile", "professional profile",
            "technical skills", "skills", "core skills", "key skills",
            "competencies", "core competencies", "technical competencies",
            "skills and expertise", "skills & expertise", "technologies",
            "tools and technologies", "tools & technologies",
            "programming skills", "technical proficiencies",
            "projects", "project", "academic projects", "personal projects",
            "selected projects", "project experience", "portfolio",
            "education", "soft skills", "languages", "work experience",
            "professional experience", "experience", "internship", "internships"
    );

    // Docker là công nghệ container cụ thể; Git/Maven hoặc framework backend
    // không đủ chứng minh ứng viên có kiến thức Docker. Trong phạm vi đồ án,
    // chỉ nhận Docker khi SKILL_MATCHING tìm thấy tên/alias trực tiếp trong CV.
    private static final Set<String> DIRECT_EVIDENCE_ONLY_SKILLS = Set.of("docker");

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
    private final AiProvider aiProvider;
    private final ObjectMapper objectMapper;

    public SemanticMatchingTaskHandler(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            AnalysisSkillRepository analysisSkillRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository,
            AiProvider aiProvider,
            ObjectMapper objectMapper
    ) {
        this.analysisRepository = Objects.requireNonNull(analysisRepository);
        this.cvSnapshotRepository = Objects.requireNonNull(cvSnapshotRepository);
        this.jdSnapshotRepository = Objects.requireNonNull(jdSnapshotRepository);
        this.analysisSkillRepository = Objects.requireNonNull(analysisSkillRepository);
        this.skillRepository = Objects.requireNonNull(skillRepository);
        this.skillSynonymRepository = Objects.requireNonNull(skillSynonymRepository);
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
                .filter(skill -> !DIRECT_EVIDENCE_ONLY_SKILLS.contains(
                        normalize(skill.getSkillNameSnapshot())
                ))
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

        String prompt = buildPrompt(missingInputs, cvInputs);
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

        // Backend chỉ chấp nhận ID thuộc hai danh sách đầu vào và CV evidence đã xác minh.
        // Nếu AI trả nhiều candidate cho cùng một kỹ năng JD, bỏ qua nhóm đó thay vì
        // tự chọn một candidate theo ID hoặc thứ tự phản hồi không đáng tin cậy.
        Map<Long, List<SemanticMatch>> proposalsByMissingSkill = proposedMatches.stream()
                .filter(proposal -> missingBySkillId.containsKey(proposal.missingSkillId()))
                .filter(proposal -> evidenceBySkillId.containsKey(proposal.relatedSkillId()))
                .filter(proposal -> !Objects.equals(
                        proposal.missingSkillId(), proposal.relatedSkillId()))
                .filter(proposal -> proposal.relationReason() != null
                        && !proposal.relationReason().isBlank())
                .collect(java.util.stream.Collectors.groupingBy(
                        SemanticMatch::missingSkillId,
                        LinkedHashMap::new,
                        java.util.stream.Collectors.toList()
                ));

        List<SemanticMatch> validatedProposals = proposalsByMissingSkill.values().stream()
                .filter(proposals -> proposals.size() == 1)
                .map(proposals -> proposals.get(0))
                .sorted(Comparator.comparing(SemanticMatch::missingSkillId))
                .toList();

        // Một kỹ năng CV có thể hỗ trợ nhiều kỹ năng JD.
        // Mỗi kỹ năng JD chỉ nhận tối đa một quan hệ để tránh cộng điểm trùng.
        Set<Long> updatedMissingSkillIds = new HashSet<>();
        List<AnalysisSkill> updatedSkills = new ArrayList<>();

        for (SemanticMatch proposal : validatedProposals) {
            AnalysisSkill missingSkill = missingBySkillId.get(proposal.missingSkillId());
            CvSkillEvidence relatedEvidence = evidenceBySkillId.get(proposal.relatedSkillId());
            if (missingSkill == null || relatedEvidence == null) {
                continue;
            }
            if (updatedMissingSkillIds.contains(proposal.missingSkillId())) {
                continue;
            }

            missingSkill.updateSemanticMatchResult(
                    relatedEvidence.skill().getName(),
                    proposal.relationReason().strip(),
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

            CvSkillEvidence bestEvidence = null;
            int bestEvidenceScore = Integer.MIN_VALUE;
            Set<String> visitedOccurrences = new HashSet<>();

            // Scan every occurrence of every alias. The first occurrence may
            // be only a skills-list mention while a later project bullet
            // contains stronger evidence of practical use.
            for (String alias : aliases) {
                Matcher matcher = buildSkillPattern(alias).matcher(cvText);

                while (matcher.find()) {
                    int start = matcher.start();
                    int end = matcher.end();
                    String occurrenceKey = start + ":" + end;
                    if (!visitedOccurrences.add(occurrenceKey)) {
                        continue;
                    }

                    String evidenceText = extractEvidenceContext(cvText, start, end);
                    int evidenceScore = scoreEvidenceContext(
                            cvText,
                            start,
                            evidenceText
                    );

                    if (bestEvidence == null
                            || evidenceScore > bestEvidenceScore
                            || (evidenceScore == bestEvidenceScore
                            && start < bestEvidence.start())) {
                        bestEvidence = new CvSkillEvidence(
                                skill,
                                evidenceText,
                                start
                        );
                        bestEvidenceScore = evidenceScore;
                    }
                }
            }

            if (bestEvidence != null) {
                result.put(skill.getId(), bestEvidence);
            }
        }

        return result;
    }

    /**
     * Dùng toàn bộ dòng chứa kỹ năng làm evidence để không cắt mất động từ
     * hành động nằm xa tên kỹ năng. Với dòng bất thường quá dài, thu hẹp
     * về câu chứa kỹ năng để tránh gửi toàn bộ CV vào prompt.
     */
    private String extractEvidenceContext(String text, int start, int end) {
        int lineStart = text.lastIndexOf('\n', Math.max(0, start - 1)) + 1;
        int lineEnd = text.indexOf('\n', end);
        if (lineEnd < 0) {
            lineEnd = text.length();
        }

        String line = text.substring(lineStart, lineEnd).strip();
        boolean singleLineDocument = text.indexOf('\\n') < 0;
        if (line.length() <= MAX_EVIDENCE_LINE_LENGTH && !singleLineDocument) {
            return line;
        }

        int sentenceStart = lineStart;
        for (int i = start - 1; i >= lineStart; i--) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == ';') {
                sentenceStart = i + 1;
                break;
            }
        }

        int sentenceEnd = lineEnd;
        for (int i = end; i < lineEnd; i++) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?' || c == ';') {
                sentenceEnd = i + 1;
                break;
            }
        }

        return text.substring(sentenceStart, sentenceEnd).strip();
    }

    private int scoreEvidenceContext(
            String cvText,
            int occurrenceStart,
            String evidenceText
    ) {
        int score = 0;
        if (USAGE_ACTION_PATTERN.matcher(evidenceText).find()) {
            score += 4;
        }
        if (PRACTICAL_CONTEXT_PATTERN.matcher(evidenceText).find()) {
            score += 1;
        }
        if (SKILL_LIST_CONTEXT_PATTERN.matcher(evidenceText).find()) {
            score -= 2;
        }
        score += scoreSectionContext(cvText, occurrenceStart);
        return score;
    }

    private int scoreSectionContext(String text, int position) {
        int currentLineStart = text.lastIndexOf(
                '\n',
                Math.max(0, position - 1)
        ) + 1;
        int cursor = currentLineStart - 1;

        for (int scannedLines = 0; cursor >= 0 && scannedLines < 50; scannedLines++) {
            int previousLineStart = text.lastIndexOf('\n', cursor - 1) + 1;
            String line = text.substring(previousLineStart, cursor).strip();
            cursor = previousLineStart - 1;

            if (line.isBlank()) {
                continue;
            }

            String heading = line
                    .replaceFirst("^#{1,6}\\s*", "")
                    .replaceFirst("^\\d+(?:\\.\\d+)*[.)]?\\s*", "")
                    .replaceFirst("^[-*+•▪◦]\\s*", "")
                    .replaceFirst(":$", "");
            heading = SkillNameNormalizer.normalize(heading);
            if (heading == null) {
                continue;
            }

            if (PROJECT_EXPERIENCE_HEADINGS.contains(heading)) {
                return 3;
            }
            if (SKILL_SECTION_HEADINGS.contains(heading)) {
                return -2;
            }
            if (CV_SECTION_HEADINGS.contains(heading)) {
                return 0;
            }
        }
        return 0;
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
            List<CvSkillInput> cvSkills
    ) {
        try {
            String missingJson = objectMapper.writeValueAsString(missingSkills);
            String cvJson = objectMapper.writeValueAsString(cvSkills);

            return """
                    Bạn là chuyên gia đánh giá mức độ liên quan về mặt chuyên môn giữa kỹ năng tuyển dụng.
                    Hãy đánh giá ngữ nghĩa dựa trên nội dung và bằng chứng, không dựa trên việc hai kỹ năng
                    cùng thuộc lĩnh vực CNTT.

                    NHIỆM VỤ:
                    Với từng kỹ năng JD đang thiếu, tìm tối đa MỘT kỹ năng tốt nhất trong cvSkills
                    có thể chứng minh ứng viên đã có năng lực nền tảng hoặc thành phần chuyên môn
                    liên hệ trực tiếp và thực sự hỗ trợ kỹ năng JD. Không coi đó là kỹ năng tương đương.
                    Chỉ trả kết quả khi có căn cứ chuyên môn rõ ràng.
                    Nếu không có candidate đủ phù hợp, không tạo kết quả cho kỹ năng JD đó.

                    NGUYÊN TẮC:
                    - missingSkillId chỉ được lấy từ missingSkills.
                    - relatedSkillId chỉ được lấy từ cvSkills.
                    - cvSkills đã được Backend xác minh là kỹ năng HARD, ACTIVE và có bằng chứng
                      xuất hiện trực tiếp trong CV. Không tự tạo thêm kỹ năng hoặc bằng chứng.
                    - Đọc jdContext và cvEvidence để đánh giá ngữ cảnh, không chỉ so khớp tên.
                    - Chỉ coi là liên quan khi candidate có quan hệ chuyên môn cụ thể, có thể giải thích
                      được vì sao năng lực đó hỗ trợ hoặc là nền tảng đáng kể cho yêu cầu JD.
                    - Không coi hai kỹ năng là liên quan chỉ vì cùng ngôn ngữ, framework, công cụ,
                      lĩnh vực rộng hoặc cùng hệ sinh thái.
                    - Không coi kỹ năng gần tên, cùng nhóm hoặc thường đi chung là tương đương.
                    - Không đề xuất kỹ năng trùng chính nó.
                    - Mỗi missingSkillId chỉ được xuất hiện tối đa một lần trong matches.
                    - relationReason phải giải thích cụ thể mối liên hệ dựa trên dữ liệu được cung cấp.
                    - Không có kết quả phù hợp thì trả matches là mảng rỗng.

                    ĐỊNH DẠNG:
                    Chỉ trả JSON hợp lệ, không Markdown và không văn bản ngoài JSON:
                    {
                      "matches": [
                        {
                          "missingSkillId": 10,
                          "relatedSkillId": 15,
                          "relationReason": "Giải thích cụ thể dựa trên ngữ cảnh và bằng chứng."
                        }
                      ]
                    }

                    missingSkills:
                    """ + missingJson + "\n\ncvSkills:\n" + cvJson;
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
        String normalizedAlias = SkillNameNormalizer.normalize(alias);
        if (normalizedAlias == null) {
            return Pattern.compile("(?!)");
        }

        String[] tokens = normalizedAlias.split("\\s+");
        String tokenSeparator = "[\\s\\-\\u2010-\\u2015_/]+";
        StringBuilder expression = new StringBuilder();

        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                expression.append(tokenSeparator);
            }
            expression.append(Pattern.quote(tokens[i]));
            // Match API and APIs without pluralizing arbitrary skill names.
            if ("api".equals(tokens[i])) {
                expression.append("(?:s)?");
            }
        }

        String javaEditionExclusion = "";
        if ("java".equals(normalizedAlias)) {
            javaEditionExclusion = "(?!" + tokenSeparator
                    + "(?:SE|EE|Enterprise[\\s\\-]+Edition)\\b)";
        }

        return Pattern.compile(
                "(?<![\\p{L}\\p{N}_])" + expression + javaEditionExclusion
                        + "(?![\\p{L}\\p{N}_])",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
        );
    }

    private String normalize(String value) {
        return SkillNameNormalizer.normalize(value);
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

    private record CvSkillEvidence(Skill skill, String evidenceText, int start) {}

    private record SemanticMatch(
            Long missingSkillId,
            Long relatedSkillId,
            String relationReason
    ) {}
}
