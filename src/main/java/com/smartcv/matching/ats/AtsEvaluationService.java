package com.smartcv.matching.ats;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.CandidateProfile;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillSynonym;

import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import com.smartcv.skill.SkillNameNormalizer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Service đánh giá 4 tiêu chí ATS cơ bản.
 *
 * ATS-01: Contact Information
 * ATS-02: CV Structure
 * ATS-03: CV Length
 * ATS-04: Term Recognition
 *
 * Service chỉ đánh giá và lưu kết quả từng tiêu chí.
 * Việc tính ATS Score do AtsScoreCalculator đảm nhiệm.
 */
@Service
public class AtsEvaluationService {

    private static final String ATS_01 = "ATS-01";
    private static final String ATS_02 = "ATS-02";
    private static final String ATS_03 = "ATS-03";
    private static final String ATS_04 = "ATS-04";

    private static final String NAME_01 = "Contact Information";
    private static final String NAME_02 = "CV Structure";
    private static final String NAME_03 = "CV Length";
    private static final String NAME_04 = "Term Recognition";

    // =========================================================
    // REGEX
    // =========================================================

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "(?i)(?<![A-Z0-9._%+-])"
                    + "[A-Z0-9._%+-]+"
                    + "@"
                    + "[A-Z0-9.-]+"
                    + "\\.[A-Z]{2,}"
                    + "(?![A-Z0-9.-])"
    );

    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "(?<!\\d)"
                    + "(?:\\+84|0)"
                    + "[\\s.-]?"
                    + "(?:3[2-9]|5[25689]|7[06-9]|8[1-9]|9[0-46-9])"
                    + "(?:[\\s.-]?\\d){7}"
                    + "(?!\\d)"
    );

    private static final Pattern NAME_PATTERN = Pattern.compile(
            "^[\\p{L}][\\p{L}'’.-]*"
                    + "(?:\\s+[\\p{L}][\\p{L}'’.-]*){1,3}$"
    );

    // =========================================================
    // DEPENDENCIES
    // =========================================================

    private final AnalysisRepository analysisRepository;
    private final CvSnapshotRepository cvSnapshotRepository;
    private final AtsResultRepository atsResultRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;

    public AtsEvaluationService(
            AnalysisRepository analysisRepository,
            CvSnapshotRepository cvSnapshotRepository,
            AtsResultRepository atsResultRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.cvSnapshotRepository = cvSnapshotRepository;
        this.atsResultRepository = atsResultRepository;
        this.skillRepository = skillRepository;
        this.skillSynonymRepository = skillSynonymRepository;
    }

    // =========================================================
    // MAIN METHOD
    // =========================================================

    /**
     * Đánh giá và lưu kết quả 4 tiêu chí ATS.
     *
     * Có thể thực hiện lại nhiều lần:
     * - Chưa có kết quả: tạo mới.
     * - Đã có kết quả: cập nhật kết quả cũ.
     */
    @Transactional
    public void evaluate(Long analysisId) {

        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID không hợp lệ"
            );
        }

        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis ID: " + analysisId
                ));

        CvSnapshot snapshot = cvSnapshotRepository
                .findByAnalysis_Id(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy CV Snapshot cho Analysis ID: "
                                + analysisId
                ));

        String cvText = snapshot.getExtractedText();

        if (cvText == null || cvText.isBlank()) {
            throw new IllegalStateException(
                    "Nội dung CV không tồn tại hoặc rỗng"
            );
        }

        evaluateContactInformation(analysis, cvText);

        evaluateCvStructure(
                analysis,
                cvText,
                snapshot.getCandidateProfile()
        );

        evaluateCvLength(
                analysis,
                cvText,
                snapshot
        );

        evaluateTermRecognition(
                analysis,
                cvText
        );
    }

    // =========================================================
    // ATS-01: CONTACT INFORMATION
    // =========================================================

    /**
     * Kiểm tra 3 thông tin:
     * - Họ tên.
     * - Email.
     * - Số điện thoại.
     *
     * PASS: Có đủ 3 thông tin.
     * WARN: Có 1 hoặc 2 thông tin.
     * FAIL: Không có thông tin nào.
     */
    private void evaluateContactInformation(
            Analysis analysis,
            String cvText
    ) {

        boolean hasName = containsCandidateName(cvText);

        boolean hasEmail = EMAIL_PATTERN
                .matcher(cvText)
                .find();

        boolean hasPhone = PHONE_PATTERN
                .matcher(cvText)
                .find();

        int matchedFields = 0;

        if (hasName) {
            matchedFields++;
        }

        if (hasEmail) {
            matchedFields++;
        }

        if (hasPhone) {
            matchedFields++;
        }

        AtsResultStatus status;

        if (matchedFields == 3) {
            status = AtsResultStatus.PASS;
        } else if (matchedFields > 0) {
            status = AtsResultStatus.WARN;
        } else {
            status = AtsResultStatus.FAIL;
        }

        String explanation = String.format(
                Locale.ROOT,
                "Nhận diện được %d/3 thông tin liên hệ: "
                        + "họ tên=%s, email=%s, số điện thoại=%s.",
                matchedFields,
                hasName ? "có" : "không",
                hasEmail ? "có" : "không",
                hasPhone ? "có" : "không"
        );

        saveResult(
                analysis,
                ATS_01,
                NAME_01,
                status,
                explanation
        );
    }

    /**
     * Heuristic nhận diện họ tên:
     * - Kiểm tra 5 dòng không rỗng đầu tiên.
     * - Tên có từ 2 đến 4 thành phần.
     * - Bỏ qua một số tiêu đề CV phổ biến.
     *
     * Đây không phải phương pháp xác thực danh tính.
     */
    private boolean containsCandidateName(String cvText) {

        String[] lines = cvText.split("\\R");

        int inspectedLines = 0;

        for (String line : lines) {

            String candidate = line.trim();

            if (candidate.isEmpty()) {
                continue;
            }

            inspectedLines++;

            if (inspectedLines > 5) {
                break;
            }

            if (isExcludedNameLine(candidate)) {
                continue;
            }

            if (NAME_PATTERN.matcher(candidate).matches()) {
                return true;
            }
        }

        return false;
    }

    /**
     * Loại bỏ các dòng không phù hợp để nhận diện tên.
     */
    private boolean isExcludedNameLine(String line) {

        String normalized = normalize(line);

        return normalized.contains("@")
                || PHONE_PATTERN.matcher(line).find()
                || normalized.matches(
                "^(profile|summary|resume|curriculum vitae|"
                        + "contact|contact information|"
                        + "personal information|"
                        + "professional summary|"
                        + "career objective|"
                        + "ho so|thong tin ca nhan|"
                        + "muc tieu nghe nghiep)$"
        );
    }

    // =========================================================
    // ATS-02: CV STRUCTURE
    // =========================================================

    /**
     * Kiểm tra cấu trúc CV dựa trên CandidateProfile.
     *
     * PASS: Nhận diện từ 3 mục phù hợp trở lên.
     * WARN: Nhận diện 1-2 mục.
     * FAIL: Không nhận diện được mục nào.
     */
    private void evaluateCvStructure(
            Analysis analysis,
            String cvText,
            CandidateProfile profile
    ) {

        Map<String, Set<String>> expectedSections =
                getExpectedSections(profile);

        /*
         * Chuẩn hóa từng dòng riêng biệt và ánh xạ alias về một section
         * chuẩn. Nhiều heading đồng nghĩa không được đếm thành nhiều mục.
         */
        Map<String, String> canonicalByAlias = new HashMap<>();
        expectedSections.forEach((canonical, aliases) ->
                aliases.forEach(alias ->
                        canonicalByAlias.put(normalizeSectionHeading(alias), canonical)
                )
        );

        Set<String> detectedSections = new LinkedHashSet<>();

        for (String line : cvText.split("\\R")) {
            String normalizedLine = normalizeSectionHeading(line);
            String canonical = canonicalByAlias.get(normalizedLine);
            if (canonical != null) {
                detectedSections.add(canonical);
            }
        }

        int sectionCount = detectedSections.size();

        AtsResultStatus status;

        if (sectionCount >= 3) {
            status = AtsResultStatus.PASS;
        } else if (sectionCount >= 1) {
            status = AtsResultStatus.WARN;
        } else {
            status = AtsResultStatus.FAIL;
        }

        String explanation = String.format(
                Locale.ROOT,
                "Nhận diện được %d mục cấu trúc phù hợp: %s.",
                sectionCount,
                sectionCount == 0
                        ? "không phát hiện mục phù hợp"
                        : String.join(", ", detectedSections)
        );

        saveResult(
                analysis,
                ATS_02,
                NAME_02,
                status,
                explanation
        );
    }

    /**
     * Danh sách tiêu đề mục tham chiếu theo hồ sơ ứng viên.
     */
    private Map<String, Set<String>> getExpectedSections(
            CandidateProfile profile
    ) {
        Map<String, Set<String>> allSections = new LinkedHashMap<>();
        allSections.put("Education", Set.of(
                "Education", "Academic Background", "Educational Background",
                "Academic Qualifications", "Học vấn", "Trình độ học vấn"
        ));
        allSections.put("Experience", Set.of(
                "Experience", "Work Experience", "Professional Experience",
                "Employment History", "Career History", "Work History",
                "Relevant Experience", "Kinh nghiệm", "Kinh nghiệm làm việc"
        ));
        allSections.put("Internship", Set.of(
                "Internship", "Internships", "Thực tập", "Kinh nghiệm thực tập"
        ));
        allSections.put("Projects", Set.of(
                "Projects", "Project", "Academic Projects", "Personal Projects",
                "Selected Projects", "Project Experience", "Portfolio",
                "Dự án", "Các dự án", "Dự án cá nhân"
        ));
        allSections.put("Skills", Set.of(
                "Skills", "Technical Skills", "Core Skills", "Key Skills",
                "Competencies", "Core Competencies", "Technical Competencies",
                "Skills and Expertise", "Skills & Expertise", "Technologies",
                "Tools and Technologies", "Tools & Technologies",
                "Programming Skills", "Technical Proficiencies",
                "Kỹ năng", "Kỹ năng chuyên môn", "Kỹ năng kỹ thuật", "Công nghệ"
        ));
        allSections.put("Certifications", Set.of(
                "Certifications", "Certificates", "Licenses",
                "Licenses and Certifications", "Licenses & Certifications",
                "Professional Certifications", "Chứng chỉ"
        ));
        allSections.put("Summary", Set.of(
                "Summary", "Professional Summary", "Profile",
                "Professional Profile", "About Me", "Career Objective",
                "Objective", "Tóm tắt", "Giới thiệu bản thân",
                "Mục tiêu nghề nghiệp"
        ));

        List<String> expectedOrder;
        if (profile == CandidateProfile.EARLY_CAREER) {
            expectedOrder = List.of(
                    "Education", "Experience", "Internship",
                    "Projects", "Skills", "Certifications"
            );
        } else if (profile == CandidateProfile.EXPERIENCED) {
            expectedOrder = List.of(
                    "Experience", "Skills", "Education",
                    "Summary", "Certifications", "Projects"
            );
        } else {
            expectedOrder = List.of(
                    "Education", "Experience", "Skills",
                    "Projects", "Summary", "Certifications"
            );
        }

        Map<String, Set<String>> expected = new LinkedHashMap<>();
        for (String section : expectedOrder) {
            expected.put(section, allSections.get(section));
        }
        return expected;
    }

    /**
     * Chuẩn hóa heading, không chuẩn hóa nội dung bullet thông thường.
     * Hỗ trợ Markdown, số thứ tự, bullet và dấu hai chấm cuối dòng.
     */
    private String normalizeSectionHeading(String line) {
        if (line == null) {
            return "";
        }

        String normalized = normalize(line)
                .replaceFirst("^#{1,6}\\s*", "")
                .replaceFirst("^\\d+(?:\\.\\d+)*[.)]?\\s*", "")
                .replaceFirst("^[-*+•▪◦]\\s*", "")
                .replaceAll("[:：]+$", "")
                .trim();

        return normalized;
    }

    // =========================================================
    // ATS-03: CV LENGTH
    // =========================================================

    /**
     * Đánh giá độ dài CV dựa trên:
     * - Số trang.
     * - Số từ.
     *
     * EARLY_CAREER:
     *   1-2 trang, 300-800 từ.
     *
     * EXPERIENCED:
     *   2-3 trang, 500-1200 từ.
     *
     * UNKNOWN:
     *   1-3 trang, 300-1200 từ.
     *
     * PASS: Cả hai chỉ số đạt.
     * WARN: Chỉ một chỉ số đạt.
     * FAIL: Cả hai chỉ số không đạt.
     */
    private void evaluateCvLength(
            Analysis analysis,
            String cvText,
            CvSnapshot snapshot
    ) {

        Integer pageCount = snapshot.getPageCount();

        if (pageCount == null || pageCount <= 0) {
            throw new IllegalStateException(
                    "Không có thông tin số trang CV"
            );
        }

        /*
         * ATS-03 có thể chạy độc lập với CV_STATISTICS.
         * Nếu wordCount chưa được tính, tự đếm từ extractedText.
         */
        int wordCount = snapshot.getWordCount() != null
                ? snapshot.getWordCount()
                : countWords(cvText);

        CandidateProfile profile =
                snapshot.getCandidateProfile();

        int minPages;
        int maxPages;
        int minWords;
        int maxWords;

        if (profile == CandidateProfile.EARLY_CAREER) {

            minPages = 1;
            maxPages = 2;
            minWords = 300;
            maxWords = 800;

        } else if (profile == CandidateProfile.EXPERIENCED) {

            minPages = 2;
            maxPages = 3;
            minWords = 500;
            maxWords = 1200;

        } else {

            minPages = 1;
            maxPages = 3;
            minWords = 300;
            maxWords = 1200;
        }

        boolean pageInRange =
                pageCount >= minPages
                        && pageCount <= maxPages;

        boolean wordInRange =
                wordCount >= minWords
                        && wordCount <= maxWords;

        AtsResultStatus status;

        if (pageInRange && wordInRange) {
            status = AtsResultStatus.PASS;
        } else if (pageInRange || wordInRange) {
            status = AtsResultStatus.WARN;
        } else {
            status = AtsResultStatus.FAIL;
        }

        String explanation = String.format(
                Locale.ROOT,
                "CV có %d trang và %d từ. "
                        + "Khoảng tham chiếu: %d-%d trang, %d-%d từ. "
                        + "Số trang=%s; số từ=%s.",
                pageCount,
                wordCount,
                minPages,
                maxPages,
                minWords,
                maxWords,
                pageInRange ? "đạt" : "không đạt",
                wordInRange ? "đạt" : "không đạt"
        );

        saveResult(
                analysis,
                ATS_03,
                NAME_03,
                status,
                explanation
        );
    }

    /**
     * Đếm từ theo khoảng trắng.
     */
    private int countWords(String text) {

        if (text == null || text.isBlank()) {
            return 0;
        }

        String normalized = text
                .replaceAll("(?U)\\s+", " ")
                .strip();

        if (normalized.isEmpty()) {
            return 0;
        }

        return normalized.split(" ").length;
    }

    // =========================================================
    // ATS-04: TERM RECOGNITION
    // =========================================================

    /**
     * Nhận diện thuật ngữ kỹ năng trong CV.
     *
     * Chỉ sử dụng:
     * - Skill có trạng thái ACTIVE.
     * - Synonym thuộc Skill ACTIVE.
     *
     * PASS: Nhận diện ít nhất một thuật ngữ.
     * WARN: Không nhận diện được hoặc từ điển rỗng.
     *
     * V1 không sử dụng FAIL cho ATS-04.
     * Không so sánh với từ khóa trong JD.
     */
    private void evaluateTermRecognition(
            Analysis analysis,
            String cvText
    ) {

        List<Skill> activeSkills =
                skillRepository.findAllByStatusOrderByNameAsc(
                        SkillStatus.ACTIVE
                );

        Set<String> dictionaryTerms = new LinkedHashSet<>();

        for (Skill skill : activeSkills) {

            if (skill.getName() != null
                    && !skill.getName().isBlank()) {

                dictionaryTerms.add(skill.getName());
            }

            List<SkillSynonym> synonyms =
                    skillSynonymRepository
                            .findAllBySkill_IdOrderBySynonymAsc(
                                    skill.getId()
                            );

            for (SkillSynonym synonym : synonyms) {

                if (synonym.getSynonym() != null
                        && !synonym.getSynonym().isBlank()) {

                    dictionaryTerms.add(
                            synonym.getSynonym()
                    );
                }
            }
        }

        List<String> recognizedTerms = new ArrayList<>();

        for (String term : dictionaryTerms) {

            if (containsTerm(cvText, term)) {
                recognizedTerms.add(term);
            }
        }

        AtsResultStatus status =
                recognizedTerms.isEmpty()
                        ? AtsResultStatus.WARN
                        : AtsResultStatus.PASS;

        String explanation;

        if (dictionaryTerms.isEmpty()) {

            explanation =
                    "Từ điển kỹ năng ACTIVE chưa có dữ liệu phù hợp "
                            + "để nhận diện thuật ngữ.";

        } else if (recognizedTerms.isEmpty()) {

            explanation =
                    "Không nhận diện được thuật ngữ kỹ năng nào "
                            + "từ từ điển ACTIVE trong CV.";

        } else {

            explanation = String.format(
                    Locale.ROOT,
                    "Nhận diện được %d thuật ngữ kỹ năng: %s.",
                    recognizedTerms.size(),
                    String.join(", ", recognizedTerms)
            );
        }

        saveResult(
                analysis,
                ATS_04,
                NAME_04,
                status,
                explanation
        );
    }

    /**
     * Kiểm tra thuật ngữ có xuất hiện trong CV hay không.
     *
     * So khớp không phân biệt chữ hoa/chữ thường.
     * Có kiểm tra ranh giới từ để tránh:
     * - Java khớp nhầm JavaScript.
     * - SQL khớp nhầm bên trong NoSQL.
     */
    private boolean containsTerm(
            String text,
            String term
    ) {

        if (text == null || text.isBlank()
                || term == null || term.isBlank()) {
            return false;
        }

        String normalizedTerm = SkillNameNormalizer.normalize(term);
        if (normalizedTerm == null) {
            return false;
        }

        String[] words = normalizedTerm.split("\\s+");
        String tokenSeparator = "[\\s\\-\\u2010-\\u2015_/]+";
        StringBuilder regex = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            if (i > 0) {
                regex.append(tokenSeparator);
            }

            regex.append(Pattern.quote(words[i]));
            if ("api".equals(words[i])) {
                regex.append("(?:s)?");
            }
        }

        String javaEditionExclusion = "";
        if ("java".equals(normalizedTerm)) {
            javaEditionExclusion = "(?!" + tokenSeparator
                    + "(?:SE|EE|Enterprise[\\s\\-]+Edition)\\b)";
        }

        Pattern pattern = Pattern.compile(
                "(?iu)(?<![\\p{L}\\p{N}_])"
                        + regex
                        + javaEditionExclusion
                        + "(?![\\p{L}\\p{N}_])"
        );

        return pattern.matcher(text).find();
    }

    // =========================================================
    // SAVE RESULT
    // =========================================================

    /**
     * Lưu hoặc cập nhật kết quả ATS.
     *
     * Khóa định danh:
     * - Analysis ID.
     * - Criterion Code.
     *
     * Không tạo bản ghi trùng khi chạy lại.
     */
    private void saveResult(
            Analysis analysis,
            String criterionCode,
            String criterionName,
            AtsResultStatus status,
            String explanation
    ) {

        AtsResult existing = atsResultRepository
                .findByAnalysis_IdAndCriterionCode(
                        analysis.getId(),
                        criterionCode
                )
                .orElse(null);

        if (existing == null) {

            AtsResult result = new AtsResult(
                    analysis,
                    criterionCode,
                    criterionName,
                    status,
                    explanation,
                    true
            );

            atsResultRepository.save(result);

        } else {

            existing.updateResult(
                    status,
                    explanation
            );
        }
    }

    // =========================================================
    // TEXT NORMALIZATION
    // =========================================================

    /**
     * Chuẩn hóa chuỗi:
     * - Loại bỏ khoảng trắng đầu/cuối.
     * - Chuyển chữ thường.
     * - Gộp nhiều khoảng trắng liên tiếp.
     */
    private String normalize(String text) {

        if (text == null) {
            return "";
        }

        return text
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
