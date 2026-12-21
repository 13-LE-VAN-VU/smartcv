package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillContext;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class SkillMatchingTaskHandler implements AnalysisTaskHandler {

    /*
     * Các synonym bị loại khỏi SKILL_MATCHING.
     *
     * Không xóa hoặc sửa dữ liệu trong Database.
     * Chỉ bỏ qua khi thực hiện so khớp.
     */
    private static final Set<String> EXCLUDED_SYNONYMS = Set.of(
            "java enterprise edition",
            "java se",
            "version control"
    );

    /*
     * Từ khóa xác định kỹ năng bắt buộc.
     */
    private static final Pattern REQUIRED_PATTERN = Pattern.compile(
            "\\b(required|requirements?|required\\s+skills?|required\\s+qualifications?|"
                    + "mandatory|must\\s+have|must-have|essential|"
                    + "minimum\\s+qualification|minimum\\s+qualifications|"
                    + "bắt\\s+buộc|cần\\s+có|phải\\s+có|yêu\\s+cầu\\s+bắt\\s+buộc)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
    );

    /*
     * Tách các mệnh đề tương phản để phủ định của một kỹ năng không ảnh hưởng
     * đến kỹ năng khác trong cùng câu JD, ví dụ "Java không bắt buộc, nhưng
     * Spring Boot bắt buộc".
     */
    private static final Pattern REQUIREMENT_CLAUSE_BOUNDARY_PATTERN =
            Pattern.compile(
                    "\\b(but|however|whereas|nhưng|tuy\\s+nhiên|trong\\s+khi)\\b",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
            );

    private static final Pattern SAME_SKILL_PREFERRED_CONTINUATION_PATTERN =
            Pattern.compile(
                    "^\\s*(?:and\\s+)?(?:nice\\s+to\\s+have|preferred|desirable|a\\s+plus|bonus"
                            + "|is\\s+preferred|is\\s+desirable|is\\s+an\\s+advantage"
                            + "|ưu\\s+tiên|là\\s+lợi\\s+thế|khuyến\\s+khích)",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
            );

    private static final Pattern EXPLICIT_REQUIREMENT_PREDICATE_PATTERN =
            Pattern.compile(
                    "\\b(?:is|are|was|were|must|should|will|would)\\b"
                            + ".{0,120}\\b(required|mandatory|essential|necessary|preferred|desirable)\\b"
                            + "|\\b[\\p{L}][\\p{L}\\p{N}+#./-]*"
                            + "(?:\\s+[\\p{L}][\\p{L}\\p{N}+#./-]*){0,3}"
                            + "\\s+(?:required|mandatory|essential|necessary|preferred|desirable|"
                            + "bắt\\s+buộc|cần\\s+có|phải\\s+có|ưu\\s+tiên|lợi\\s+thế)\\b",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
            );

    /*
     * Các cách diễn đạt phủ định yêu cầu bắt buộc.
     * Phải kiểm tra trước REQUIRED_PATTERN và kế thừa heading,
     * nếu không "Java is not required" sẽ bị hiểu nhầm là REQUIRED.
     */
    private static final Pattern NOT_REQUIRED_PATTERN = Pattern.compile(
            "\\b(?:"
                    + "not\\s+(?!only\\b)(?:strictly\\s+)?(?:required|mandatory|essential|necessary|needed|compulsory)"
                    + "|not\\s+an?\\s+(?:essential|required|mandatory)\\s+(?:skill|requirement)"
                    + "|not\\s+(?:an?\\s+)?requirement"
                    + "|not\\s+(?:always|necessarily)\\s+(?:required|mandatory|essential|necessary)"
                    + "|no\\s+longer\\s+(?:required|mandatory|essential|necessary|needed)"
                    + "|(?:is|are|was|were)\\s+not\\s+(?:strictly\\s+)?(?:required|mandatory|essential|necessary|needed|compulsory)"
                    + "|(?:isn't|aren't|wasn't|weren't)\\s+(?:strictly\\s+)?(?:required|mandatory|essential|necessary|needed)"
                    + "|(?:do|does|did)\\s+not\\s+require"
                    + "|(?:don't|doesn't|didn't)\\s+require"
                    + "|no\\s+(?:specific\\s+)?requirement"
                    + "|optional"
                    + "|not\\s+(?:a\\s+)?must[- ]have"
                    + "|không\\s+(?:bắt\\s+buộc|cần(?:\\s+thiết)?|yêu\\s+cầu|phải\\s+có)"
                    + "|không\\s+phải\\s+(?:là\\s+)?(?:yêu\\s+cầu|bắt\\s+buộc)"
                    + ")\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
    );

    /*
     * Từ khóa xác định kỹ năng ưu tiên.
     */
    private static final Pattern PREFERRED_PATTERN = Pattern.compile(
            "\\b(preferred|preferred\\s+qualifications?|preferred\\s+skills?|"
                    + "nice\\s+to\\s+have|nice-to-have|bonus|bonus\\s+points|"
                    + "desirable|a\\s+plus|(?:is|are|would\\s+be|will\\s+be)\\s+an\\s+advantage|"
                    + "ưu\\s+tiên|là\\s+lợi\\s+thế|có\\s+thêm\\s+là\\s+lợi\\s+thế|khuyến\\s+khích)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
    );

    private static final Pattern REQUIRED_SECTION_PATTERN = Pattern.compile(
            "^(requirements?|required skills?|required qualifications?|minimum qualifications?|must have|must-haves|kỹ năng bắt buộc|yêu cầu bắt buộc|bắt buộc)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
    );

    private static final Pattern PREFERRED_SECTION_PATTERN = Pattern.compile(
            "^(preferred|preferred qualifications?|preferred skills?|nice to have|nice-to-have|bonus points?|kỹ năng ưu tiên|ưu tiên|lợi thế)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS
    );

    /*
     * Các động từ thường thể hiện việc áp dụng kỹ năng.
     * Chỉ dùng để ưu tiên bằng chứng; Context Classification vẫn quyết định
     * USED / MENTIONED / LEARNING / UNKNOWN.
     */
    private static final Pattern USAGE_ACTION_PATTERN = Pattern.compile(
            "\\b(developed|implemented|built|created|designed|used|applied|integrated|"
                    + "tested|deployed|maintained|configured|wrote|debugged|programmed|"
                    + "automated|optimized|managed|documented)\\b"
                    + "|đã\\s+(sử\\s+dụng|xây\\s+dựng|phát\\s+triển|triển\\s+khai|"
                    + "thiết\\s+kế|tích\\s+hợp|kiểm\\s+thử|viết|vận\\s+dụng)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern SKILL_LIST_CONTEXT_PATTERN = Pattern.compile(
            "\\b(technical\\s+skills|core\\s+skills|skills|competencies|"
                    + "technologies|tools|programming\\s+languages)\\b"
                    + "|kỹ\\s+năng|công\\s+nghệ",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern PRACTICAL_CONTEXT_PATTERN = Pattern.compile(
            "\\b(project|application|system|api|module|feature|service|website|task)\\b"
                    + "|dự\\s+án|ứng\\s+dụng|hệ\\s+thống|chức\\s+năng",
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

    private final AnalysisRepository analysisRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final JdSnapshotRepository jdSnapshotRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;
    private final AnalysisSkillRepository analysisSkillRepository;

    public SkillMatchingTaskHandler(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            JdSnapshotRepository jdSnapshotRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository,
            AnalysisSkillRepository analysisSkillRepository
    ) {
        this.analysisRepository = Objects.requireNonNull(
                analysisRepository
        );

        this.cvSnapshotRepository = Objects.requireNonNull(
                cvSnapshotRepository
        );

        this.jdSnapshotRepository = Objects.requireNonNull(
                jdSnapshotRepository
        );

        this.skillRepository = Objects.requireNonNull(
                skillRepository
        );

        this.skillSynonymRepository = Objects.requireNonNull(
                skillSynonymRepository
        );

        this.analysisSkillRepository = Objects.requireNonNull(
                analysisSkillRepository
        );
    }

    /**
     * Xác định loại Task mà Handler xử lý.
     */
    @Override
    public AnalysisTaskType getTaskType() {
        return AnalysisTaskType.SKILL_MATCHING;
    }

    /**
     * Thực hiện so khớp kỹ năng giữa CV và JD.
     *
     * Quy trình:
     * 1. Kiểm tra Analysis ID.
     * 2. Lấy Analysis, CvSnapshot và JdSnapshot.
     * 3. Kiểm tra trạng thái trích xuất CV.
     * 4. Lấy danh sách Skill ACTIVE.
     * 5. Lấy synonym hợp lệ.
     * 6. Xác định kỹ năng xuất hiện trong JD.
     * 7. Xác định mức độ yêu cầu của kỹ năng.
     * 8. Tìm bằng chứng trong CV.
     * 9. Tạo hoặc cập nhật AnalysisSkill.
     */
    @Override
    @Transactional
    public void execute(Long analysisId) {

        validateAnalysisId(analysisId);

        // 1. Lấy Analysis.
        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis có ID: " + analysisId
                ));

        // 2. Lấy CV Snapshot.
        CvSnapshot cvSnapshot = cvSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: "
                                + analysisId
                ));

        // 3. Lấy JD Snapshot.
        JdSnapshot jdSnapshot = jdSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy JD Snapshot cho Analysis ID: "
                                + analysisId
                ));

        // 4. Kiểm tra và lấy nội dung CV, JD.
        String cvText = validateCvSnapshot(cvSnapshot);
        String jdText = validateJdSnapshot(jdSnapshot);

        // 5. Lấy các kỹ năng đang hoạt động.
        List<Skill> activeSkills =
                skillRepository.findAllByStatusOrderByNameAsc(
                        SkillStatus.ACTIVE
                );

        // 6. Lấy synonym hợp lệ của các Skill ACTIVE.
        Map<Long, List<String>> synonymsBySkill =
                loadActiveSkillSynonyms(activeSkills);

        // 7. So khớp từng kỹ năng với JD và CV.
        List<AnalysisSkill> results = new ArrayList<>();

        for (Skill skill : activeSkills) {

            List<String> aliases = buildAliases(
                    skill,
                    synonymsBySkill.getOrDefault(
                            skill.getId(),
                            List.of()
                    )
            );

            // Chỉ xử lý kỹ năng xuất hiện trong JD.
            RequirementResult requirementResult =
                    findRequirementInJd(jdText, aliases);

            if (!requirementResult.found()) {
                continue;
            }

            // Tìm bằng chứng kỹ năng trong CV.
            Optional<MatchEvidence> evidence =
                    findMatchEvidence(cvText, aliases);

            SkillMatchStatus matchStatus = evidence.isPresent()
                    ? SkillMatchStatus.MATCHED
                    : SkillMatchStatus.MISSING;

            String evidenceText = evidence
                    .map(MatchEvidence::text)
                    .orElse(null);

            String evidenceLocation = evidence.isPresent()
                    ? "CV"
                    : null;

            // Tạo mới hoặc cập nhật AnalysisSkill.
            AnalysisSkill analysisSkill = findOrCreateAnalysisSkill(
                    analysis,
                    skill,
                    requirementResult.requirement(),
                    matchStatus,
                    evidenceText,
                    evidenceLocation
            );

            results.add(analysisSkill);
        }

        // 8. Lưu kết quả.
        if (!results.isEmpty()) {
            analysisSkillRepository.saveAll(results);
        }
    }

    /**
     * Kiểm tra Analysis ID hợp lệ.
     */
    private void validateAnalysisId(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID phải lớn hơn 0"
            );
        }
    }

    /**
     * Kiểm tra CV đã được trích xuất thành công.
     */
    private String validateCvSnapshot(CvSnapshot snapshot) {

        if (snapshot.getExtractionStatus()
                != CvExtractionStatus.COMPLETED) {

            throw new IllegalStateException(
                    "CV chưa được trích xuất thành công"
            );
        }

        String extractedText = snapshot.getExtractedText();

        if (extractedText == null || extractedText.isBlank()) {
            throw new IllegalStateException(
                    "Nội dung CV không được để trống"
            );
        }

        return extractedText;
    }

    /**
     * Kiểm tra nội dung JD hợp lệ.
     */
    private String validateJdSnapshot(JdSnapshot snapshot) {

        String jdContent = snapshot.getJdContent();

        if (jdContent == null || jdContent.isBlank()) {
            throw new IllegalStateException(
                    "Nội dung JD không được để trống"
            );
        }

        return jdContent;
    }

    /**
     * Lấy synonym của các Skill ACTIVE.
     *
     * Không sử dụng các synonym:
     * - Java Enterprise Edition
     * - Java SE
     * - Version Control
     *
     * Không thay đổi dữ liệu Database.
     */
    private Map<Long, List<String>> loadActiveSkillSynonyms(
            List<Skill> activeSkills
    ) {

        Map<Long, List<String>> result = new HashMap<>();

        Set<Long> activeSkillIds = activeSkills.stream()
                .map(Skill::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<SkillSynonym> allSynonyms =
                skillSynonymRepository.findAll();

        for (SkillSynonym synonym : allSynonyms) {

            if (synonym.getSkill() == null
                    || synonym.getSkill().getId() == null) {
                continue;
            }

            Long skillId = synonym.getSkill().getId();

            // Chỉ lấy synonym thuộc Skill ACTIVE.
            if (!activeSkillIds.contains(skillId)) {
                continue;
            }

            String synonymValue = synonym.getSynonym();

            if (synonymValue == null || synonymValue.isBlank()) {
                continue;
            }

            String normalized = normalizeTerm(synonymValue);

            // Bỏ qua synonym nằm trong danh sách loại trừ.
            if (EXCLUDED_SYNONYMS.contains(normalized)) {
                continue;
            }

            result.computeIfAbsent(
                    skillId,
                    ignored -> new ArrayList<>()
            ).add(synonymValue);
        }

        return result;
    }

    /**
     * Tạo danh sách tên kỹ năng và synonym.
     *
     * Tên kỹ năng chính luôn được giữ lại.
     * Synonym được sắp xếp theo độ dài giảm dần
     * để ưu tiên cụm từ dài hơn.
     */
    private List<String> buildAliases(
            Skill skill,
            List<String> synonyms
    ) {

        List<String> aliases = new ArrayList<>();

        aliases.add(skill.getName());

        aliases.addAll(synonyms);

        // CV có thể mô tả OOP bằng cụm "object-oriented design".
        // Chỉ bổ sung alias cụ thể này, không mở rộng fuzzy matching chung.
        if ("object-oriented programming".equals(normalizeTerm(skill.getName()))) {
            aliases.add("object-oriented design");
        }

        return aliases.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .sorted(
                        Comparator.comparingInt(String::length)
                                .reversed()
                )
                .toList();
    }

    /**
     * Tìm kỹ năng trong JD và xác định mức độ yêu cầu.
     *
     * Nếu kỹ năng xuất hiện nhiều lần:
     * REQUIRED > PREFERRED > UNKNOWN.
     */
    private RequirementResult findRequirementInJd(
            String jdText,
            List<String> aliases
    ) {

        boolean found = false;

        SkillRequirement highestRequirement =
                SkillRequirement.UNKNOWN;

        for (String alias : aliases) {

            Matcher matcher = buildSkillPattern(alias)
                    .matcher(jdText);

            while (matcher.find()) {

                found = true;

                SkillRequirement currentRequirement =
                        classifyRequirement(
                                jdText,
                                matcher.start(),
                                matcher.end()
                        );

                if (requirementPriority(currentRequirement)
                        > requirementPriority(highestRequirement)) {

                    highestRequirement = currentRequirement;
                }

                // REQUIRED là mức ưu tiên cao nhất.
                if (highestRequirement == SkillRequirement.REQUIRED) {
                    return new RequirementResult(
                            true,
                            highestRequirement
                    );
                }
            }
        }

        return new RequirementResult(
                found,
                highestRequirement
        );
    }

    /**
     * Phân loại mức độ yêu cầu của kỹ năng.
     *
     * Chỉ xem xét câu hoặc dòng chứa kỹ năng,
     * đồng thời kiểm tra tiêu đề ngay phía trên.
     */
    private SkillRequirement classifyRequirement(
            String jdText,
            int start,
            int end
    ) {

        String context = extractRequirementContext(
                jdText,
                start,
                end
        );

        // Phủ định cục bộ có ưu tiên cao hơn từ khóa REQUIRED hoặc
        // heading "Requirements" được kế thừa. Nếu JD đồng thời nói rõ
        // kỹ năng là preferred/nice-to-have thì vẫn giữ PREFERRED.
        if (NOT_REQUIRED_PATTERN.matcher(context).find()) {
            return PREFERRED_PATTERN.matcher(context).find()
                    ? SkillRequirement.PREFERRED
                    : SkillRequirement.UNKNOWN;
        }

        if (REQUIRED_PATTERN.matcher(context).find()) {
            return SkillRequirement.REQUIRED;
        }

        if (PREFERRED_PATTERN.matcher(context).find()) {
            return SkillRequirement.PREFERRED;
        }

        // Heading có thể cách dòng chứa kỹ năng nhiều bullet.
        // Chỉ kế thừa các heading được định nghĩa rõ; heading chung như
        // "Qualifications" không đủ căn cứ để suy ra REQUIRED/PREFERRED.
        String sectionHeading = findNearestRequirementHeading(jdText, start);
        if (sectionHeading != null) {
            if (REQUIRED_SECTION_PATTERN.matcher(sectionHeading).matches()) {
                return SkillRequirement.REQUIRED;
            }
            if (PREFERRED_SECTION_PATTERN.matcher(sectionHeading).matches()) {
                return SkillRequirement.PREFERRED;
            }
        }

        return SkillRequirement.UNKNOWN;
    }

    /**
     * Tìm heading phân loại gần nhất trước vị trí kỹ năng.
     * Quét tối đa 30 dòng để hỗ trợ nhiều bullet liên tiếp nhưng không
     * kế thừa heading quá xa qua một phần JD không liên quan.
     */
    private String findNearestRequirementHeading(String text, int skillStart) {
        int lineStart = text.lastIndexOf('\n', Math.max(0, skillStart - 1)) + 1;
        int cursor = lineStart - 1;

        for (int scannedLines = 0; cursor >= 0 && scannedLines < 30; scannedLines++) {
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
                    .replaceFirst(":$", "")
                    .strip();

            if (REQUIRED_SECTION_PATTERN.matcher(heading).matches()
                    || PREFERRED_SECTION_PATTERN.matcher(heading).matches()) {
                return heading;
            }

            // Một heading khác đánh dấu ranh giới section; không kế thừa
            // heading cũ qua section này.
            if (isHeadingLine(line)) {
                return null;
            }
        }

        return null;
    }

    private boolean isHeadingLine(String line) {
        String heading = line
                .replaceFirst("^#{1,6}\\s*", "")
                .replaceFirst("^\\d+(?:\\.\\d+)*[.)]?\\s*", "")
                .replaceFirst("^[-*+•▪◦]\\s*", "")
                .replaceFirst(":$", "")
                .strip();

        return line.startsWith("#")
                || line.endsWith(":")
                || REQUIRED_SECTION_PATTERN.matcher(heading).matches()
                || PREFERRED_SECTION_PATTERN.matcher(heading).matches();
    }

    /**
     * Lấy ngữ cảnh xung quanh vị trí kỹ năng.
     */
    private String extractRequirementContext(
            String text,
            int start,
            int end
    ) {

        int contextStart = 0;

        // Tìm đầu câu hoặc đầu dòng.
        for (int i = start - 1; i >= 0; i--) {

            char c = text.charAt(i);

            if (c == '\n'
                    || c == '.'
                    || c == '!'
                    || c == '?'
                    || c == ';') {

                contextStart = i + 1;
                break;
            }
        }

        int contextEnd = text.length();

        // Tìm cuối câu hoặc cuối dòng.
        for (int i = end; i < text.length(); i++) {

            char c = text.charAt(i);

            if (c == '\n'
                    || c == '.'
                    || c == '!'
                    || c == '?'
                    || c == ';') {

                contextEnd = i;
                break;
            }
        }

        String currentContext = text.substring(
                contextStart,
                contextEnd
        );

        // Chỉ xét mệnh đề chứa kỹ năng hiện tại. Tránh để "Java is not
        // required, but Spring Boot is required" làm cả hai kỹ năng UNKNOWN.
        int skillOffset = start - contextStart;
        Matcher clauseMatcher =
                REQUIREMENT_CLAUSE_BOUNDARY_PATTERN.matcher(currentContext);
        int relevantClauseStart = 0;
        int relevantClauseEnd = currentContext.length();

        while (clauseMatcher.find()) {
            if (clauseMatcher.start() < skillOffset) {
                relevantClauseStart = clauseMatcher.end();
            } else {
                String followingClause =
                        currentContext.substring(clauseMatcher.end());
                // "not required but nice to have" vẫn nói về cùng kỹ năng.
                // Chỉ tách khi mệnh đề sau có chủ ngữ/predicate yêu cầu riêng.
                if (!SAME_SKILL_PREFERRED_CONTINUATION_PATTERN
                        .matcher(followingClause).find()
                        && EXPLICIT_REQUIREMENT_PREDICATE_PATTERN
                        .matcher(followingClause).find()) {
                    relevantClauseEnd = clauseMatcher.start();
                    break;
                }
            }
        }

        currentContext = currentContext.substring(
                relevantClauseStart,
                relevantClauseEnd
        );

        /*
         * Tìm tiêu đề gần nhất phía trên, bỏ qua các dòng trống.
         * Hỗ trợ cả trường hợp JD có khoảng trắng giữa tiêu đề và danh sách:
         *
         * Required Skills:
         *
         * - Java
         * - Spring Boot
         *
         * Chỉ lấy một dòng không rỗng gần nhất để tránh kéo ngữ cảnh
         * từ một mục JD không liên quan.
         */
        if (contextStart > 0) {

            int previousLineEnd = contextStart - 1;
            int previousLineStart;
            String previousLine;

            do {
                previousLineStart = text.lastIndexOf(
                        '\n',
                        previousLineEnd - 1
                ) + 1;

                previousLine = text.substring(
                        previousLineStart,
                        previousLineEnd
                ).strip();

                if (!previousLine.isBlank()) {
                    break;
                }

                // Lùi qua dòng trống để tìm dòng có nội dung gần nhất.
                previousLineEnd = previousLineStart - 1;
            } while (previousLineEnd >= 0);

            if (previousLine != null
                    && !previousLine.isBlank()
                    && previousLine.length() <= 100
                    && isHeadingLine(previousLine)) {

                currentContext = previousLine + " " + currentContext;
            }
        }

        return currentContext;
    }

    /**
     * Xác định thứ tự ưu tiên của Requirement.
     */
    private int requirementPriority(
            SkillRequirement requirement
    ) {

        return switch (requirement) {

            case REQUIRED -> 3;

            case PREFERRED -> 2;

            case UNKNOWN -> 1;
        };
    }

    /**
     * Tìm kỹ năng trong CV.
     *
     * Nếu tìm thấy:
     * - Trả về đoạn văn bản làm bằng chứng.
     * - Vị trí được ghi nhận ở mức CV tổng thể.
     *
     * Nếu không tìm thấy:
     * - Trả về Optional.empty().
     */
    private Optional<MatchEvidence> findMatchEvidence(
            String cvText,
            List<String> aliases
    ) {

        MatchEvidence bestEvidence = null;
        int bestEvidenceScore = Integer.MIN_VALUE;
        Set<String> visitedOccurrences = new java.util.HashSet<>();

        // Quét toàn bộ lần xuất hiện của mọi alias thay vì dừng ở lần đầu tiên.
        for (String alias : aliases) {

            Matcher matcher = buildSkillPattern(alias)
                    .matcher(cvText);

            while (matcher.find()) {

                int start = matcher.start();
                int end = matcher.end();
                String occurrenceKey = start + ":" + end;

                // Một vị trí có thể được khớp bởi tên chính và synonym.
                if (!visitedOccurrences.add(occurrenceKey)) {
                    continue;
                }

                String evidenceText = extractEvidenceContext(
                        cvText,
                        start,
                        end
                );

                int evidenceScore = scoreEvidenceContext(cvText, start, evidenceText);

                // Ưu tiên đoạn có dấu hiệu áp dụng thực tế; nếu bằng điểm,
                // giữ lần xuất hiện sớm hơn để kết quả ổn định.
                if (bestEvidence == null
                        || evidenceScore > bestEvidenceScore
                        || (evidenceScore == bestEvidenceScore
                        && start < bestEvidence.start())) {

                    bestEvidence = new MatchEvidence(
                            evidenceText,
                            start,
                            end
                    );
                    bestEvidenceScore = evidenceScore;
                }
            }
        }

        return Optional.ofNullable(bestEvidence);
    }

    /**
     * Lấy toàn bộ dòng chứa kỹ năng làm bằng chứng.
     *
     * Không cắt cửa sổ ký tự cố định quanh tên kỹ năng vì động từ hành động
     * có thể nằm ở đầu bullet, cách tên kỹ năng hơn 100 ký tự. Giữ nguyên
     * dòng/bullet giúp bộ xếp hạng đánh giá được ngữ cảnh đầy đủ hơn.
     */
    private String extractEvidenceContext(
            String text,
            int start,
            int end
    ) {
        int lineStart = text.lastIndexOf('\n', Math.max(0, start - 1)) + 1;
        int lineEnd = text.indexOf('\n', end);

        if (lineEnd < 0) {
            lineEnd = text.length();
        }

        String lineContext = text.substring(lineStart, lineEnd).strip();

        // PDFBox đôi khi trích xuất toàn bộ CV thành một dòng.
        // Khi đó phải tách theo câu để không dùng cùng một đoạn cho cả
        // lần xuất hiện trong Skills và lần xuất hiện trong Projects.
        if (lineContext.length() > 1200 || text.indexOf('\n') < 0) {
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

        return lineContext;
    }

    /**
     * Xếp hạng chất lượng ngữ cảnh của bằng chứng.
     *
     * Đây không phải phân loại Context. Hàm chỉ giúp chọn một đoạn CV
     * có ích hơn để lưu vào evidence_text (Database hiện lưu một đoạn).
     */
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

        // Khi nội dung PDF bị ngắt dòng, tên kỹ năng trong stack công nghệ
        // có thể không nằm cùng dòng với động từ hành động. Ưu tiên vị trí
        // thuộc PROJECTS/EXPERIENCE hơn SUMMARY hoặc danh sách kỹ năng.
        score += scoreSectionContext(cvText, occurrenceStart);

        return score;
    }

    private int scoreSectionContext(String text, int position) {
        int currentLineStart = text.lastIndexOf(
                '\n',
                Math.max(0, position - 1)
        ) + 1;
        int cursor = currentLineStart - 1;

        // Chỉ quét ngược tối đa 50 dòng để xác định section gần nhất.
        for (int scannedLines = 0; cursor >= 0 && scannedLines < 50; scannedLines++) {
            int previousLineStart = text.lastIndexOf('\n', cursor - 1) + 1;
            String line = text.substring(previousLineStart, cursor).strip();
            cursor = previousLineStart - 1;

            if (line.isBlank()) {
                continue;
            }

            String heading = line
                    .replaceFirst("^#{1,6}\\s*", "")
                    .replaceFirst("^[-*+•]\\s*", "")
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

            // Gặp section khác thì dừng, không kế thừa nhầm heading cũ.
            if (CV_SECTION_HEADINGS.contains(heading)) {
                return 0;
            }
        }

        return 0;
    }

    /**
     * Tạo Regex so khớp tên kỹ năng.
     *
     * Đảm bảo:
     * - Java không khớp với JavaScript.
     * - JPA không khớp với JPAFramework.
     * - HTML không khớp với HTML5 nếu không có alias tương ứng.
     * - Hỗ trợ tên kỹ năng gồm nhiều từ.
     *
     * Riêng Java:
     * - Không nhận diện Java SE.
     * - Không nhận diện Java EE.
     * - Không nhận diện Java Enterprise Edition.
     */
    private Pattern buildSkillPattern(String alias) {

        String normalizedAlias = SkillNameNormalizer.normalize(alias);
        if (normalizedAlias == null) {
            return Pattern.compile("(?!)");
        }

        String[] tokens = normalizedAlias.split("\\s+");

        /*
         * Cho phép các cụm nhiều từ được viết với khoảng trắng,
         * dấu gạch nối hoặc dấu phân tách phổ biến.
         * Ví dụ: Spring Boot / Spring-Boot; Problem Solving / Problem-solving.
         * Không dùng dấu câu bất kỳ để hạn chế ghép nhầm các cụm từ.
         */
        String tokenSeparator = "[\\s\\-\\u2010-\\u2015_/]+";
        StringBuilder expression = new StringBuilder();

        for (int i = 0; i < tokens.length; i++) {

            if (i > 0) {
                expression.append(tokenSeparator);
            }

            expression.append(Pattern.quote(tokens[i]));

            // API thường xuất hiện ở dạng số nhiều "APIs" trong JD/CV.
            // Chỉ mở rộng acronym API để tránh plural hóa bừa mọi tên kỹ năng.
            if (tokens[i].equals("api")) {
                expression.append("(?:s)?");
            }
        }

        String javaEditionExclusion = "";

        if (normalizeTerm(alias).equals("java")) {

            javaEditionExclusion =
                    "(?!(?:[\\s\\-\\u2010-\\u2015_/]+)"
                            + "(?:SE|EE|Enterprise[\\s\\-]+Edition)\\b)";
        }

        String regex =
                "(?<![\\p{L}\\p{N}_])"
                        + expression
                        + javaEditionExclusion
                        + "(?![\\p{L}\\p{N}_])";

        return Pattern.compile(
                regex,
                Pattern.CASE_INSENSITIVE
                        | Pattern.UNICODE_CASE
        );
    }

    /**
     * Chuẩn hóa chuỗi để so sánh synonym.
     */
    private String normalizeTerm(String value) {
        return SkillNameNormalizer.normalize(value);
    }

    /**
     * Tìm AnalysisSkill đã tồn tại hoặc tạo mới.
     *
     * Không cập nhật SkillContext ở bản ghi cũ,
     * vì đây là dữ liệu thuộc trách nhiệm của
     * CONTEXT_CLASSIFICATION.
     */
    private AnalysisSkill findOrCreateAnalysisSkill(
            Analysis analysis,
            Skill skill,
            SkillRequirement requirement,
            SkillMatchStatus matchStatus,
            String evidenceText,
            String evidenceLocation
    ) {

        Optional<AnalysisSkill> existing =
                analysisSkillRepository
                        .findByAnalysis_IdAndSkill_Id(
                                analysis.getId(),
                                skill.getId()
                        );

        if (existing.isPresent()) {

            AnalysisSkill analysisSkill = existing.get();

            // Chỉ cập nhật dữ liệu thuộc SKILL_MATCHING.
            analysisSkill.updateRequirement(requirement);

            analysisSkill.updateMatchResult(
                    matchStatus,
                    evidenceText,
                    evidenceLocation
            );

            return analysisSkill;
        }

        // Context UNKNOWN chỉ được gán khi tạo mới.
        return new AnalysisSkill(
                analysis,
                skill,
                requirement,
                SkillContext.UNKNOWN,
                matchStatus,
                evidenceText,
                evidenceLocation
        );
    }

    /**
     * Kết quả nhận diện kỹ năng trong JD.
     */
    private record RequirementResult(
            boolean found,
            SkillRequirement requirement
    ) {
    }

    /**
     * Bằng chứng kỹ năng được tìm thấy trong CV.
     */
    private record MatchEvidence(
            String text,
            int start,
            int end
    ) {
    }
}
