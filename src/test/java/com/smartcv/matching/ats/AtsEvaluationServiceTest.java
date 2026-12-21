package com.smartcv.matching.ats;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.CandidateProfile;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.ProfileDetectionSource;
import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillSynonym;

import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.ats.AtsResultRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtsEvaluationServiceTest {

    private static final Long ANALYSIS_ID = 1L;

    @Mock
    private AnalysisRepository analysisRepository;

    @Mock
    private CvSnapshotRepository cvSnapshotRepository;

    @Mock
    private AtsResultRepository atsResultRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillSynonymRepository skillSynonymRepository;

    private AtsEvaluationService service;

    private Analysis analysis;

    // =========================================================
    // SETUP
    // =========================================================

    @BeforeEach
    void setUp() {

        service = new AtsEvaluationService(
                analysisRepository,
                cvSnapshotRepository,
                atsResultRepository,
                skillRepository,
                skillSynonymRepository
        );
    }

    /**
     * Chuẩn bị Analysis hợp lệ.
     *
     * Chỉ stub repository khi test cần sử dụng Analysis.
     */
    private void prepareAnalysis() {
        prepareAnalysis(true);
    }

    /**
     * Chuẩn bị Analysis hợp lệ, có thể tùy chọn stub getId().
     *
     * Một số test không sử dụng analysis.getId() (ví dụ test kiểm tra
     * validation trước khi xử lý), nên cần tránh stub thừa để không
     * gây UnnecessaryStubbingException.
     */
    private void prepareAnalysis(boolean stubId) {

        analysis = mock(Analysis.class);

        if (stubId) {
            when(analysis.getId()).thenReturn(ANALYSIS_ID);
        }

        when(analysisRepository.findById(ANALYSIS_ID))
                .thenReturn(Optional.of(analysis));
    }

    /**
     * Chuẩn bị CV Snapshot hợp lệ.
     */
    private CvSnapshot prepareSnapshot(
            String content,
            int pageCount,
            int wordCount,
            CandidateProfile profile
    ) {

        prepareAnalysis();

        CvSnapshot snapshot = new CvSnapshot(
                analysis,
                CvExtractionStatus.COMPLETED
        );

        snapshot.initializeExtractedContent(
                content,
                pageCount
        );

        snapshot.updateProfileDetection(
                profile,
                ProfileDetectionSource.JAVA,
                "Unit test",
                null
        );

        snapshot.updateStatistics(
                wordCount,
                content.length(),
                false,
                false
        );

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.of(snapshot));

        return snapshot;
    }

    /**
     * Lấy trạng thái của một tiêu chí từ kết quả được lưu.
     *
     * Mỗi lần evaluate thành công phải lưu đúng 4 kết quả
     * khi chưa có kết quả cũ.
     */
    private AtsResultStatus getSavedStatus(String criterionCode) {

        ArgumentCaptor<AtsResult> captor =
                ArgumentCaptor.forClass(AtsResult.class);

        verify(atsResultRepository, times(4))
                .save(captor.capture());

        return captor.getAllValues()
                .stream()
                .filter(result ->
                        result.getCriterionCode().equals(criterionCode))
                .map(AtsResult::getResult)
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Không tìm thấy kết quả " + criterionCode
                ));
    }

    /**
     * Lấy toàn bộ kết quả của một tiêu chí.
     */
    private AtsResult getSavedResult(String criterionCode) {

        ArgumentCaptor<AtsResult> captor =
                ArgumentCaptor.forClass(AtsResult.class);

        verify(atsResultRepository, times(4))
                .save(captor.capture());

        return captor.getAllValues()
                .stream()
                .filter(result ->
                        result.getCriterionCode().equals(criterionCode))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        "Không tìm thấy kết quả " + criterionCode
                ));
    }

    // =========================================================
    // GENERAL VALIDATION
    // =========================================================

    @Test
    void evaluate_shouldRejectNullAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.evaluate(null)
        );

        verifyNoInteractions(analysisRepository);
    }

    @Test
    void evaluate_shouldRejectInvalidAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.evaluate(0L)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> service.evaluate(-1L)
        );

        verifyNoInteractions(analysisRepository);
    }

    @Test
    void evaluate_shouldThrowWhenAnalysisNotFound() {

        when(analysisRepository.findById(ANALYSIS_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.evaluate(ANALYSIS_ID)
        );

        verifyNoInteractions(cvSnapshotRepository);
    }

    @Test
    void evaluate_shouldThrowWhenSnapshotNotFound() {

        prepareAnalysis(false);

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> service.evaluate(ANALYSIS_ID)
        );
    }

    @Test
    void evaluate_shouldRejectEmptyCvText() {

        prepareAnalysis(false);

        /*
         * Không gọi initializeExtractedContent() với chuỗi rỗng,
         * vì chính entity đã có validation từ chối trường hợp này.
         *
         * Mock Snapshot để kiểm tra riêng validation của Service.
         */
        CvSnapshot snapshot = mock(CvSnapshot.class);

        when(snapshot.getExtractedText()).thenReturn(" ");

        when(cvSnapshotRepository.findByAnalysis_Id(ANALYSIS_ID))
                .thenReturn(Optional.of(snapshot));

        assertThrows(
                IllegalStateException.class,
                () -> service.evaluate(ANALYSIS_ID)
        );

        verify(atsResultRepository, never())
                .save(any(AtsResult.class));
    }

    // =========================================================
    // ATS-01: CONTACT INFORMATION
    // =========================================================

    @Test
    void ats01_shouldPassWhenAllContactInformationExists() {

        String content = """
                Nguyen Van A
                email@example.com
                0912345678
                Education
                Java Spring Boot
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-01")
        );
    }

    @Test
    void ats01_shouldWarnWhenSomeContactInformationExists() {

        String content = """
                Nguyen Van A
                email@example.com
                Education
                Java Spring Boot
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-01")
        );
    }

    @Test
    void ats01_shouldFailWhenNoContactInformationExists() {

        String content = """
                Education
                Projects
                Skills
                Certifications
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.FAIL,
                getSavedStatus("ATS-01")
        );
    }

    // =========================================================
    // ATS-02: CV STRUCTURE
    // =========================================================

    @Test
    void ats02_shouldPassWhenAtLeastThreeSectionsExist() {

        String content = """
                Nguyen Van A
                Education
                Projects
                Skills
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-02")
        );
    }

    @Test
    void ats02_shouldWarnWhenOneOrTwoSectionsExist() {

        String content = """
                Nguyen Van A
                Education
                Projects
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-02")
        );
    }

    @Test
    void ats02_shouldRecognizeCommonHeadingAliases() {
        String content = """
                Nguyen Van A
                ## TECHNICAL SKILLS
                Academic Projects:
                Professional Experience
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-02")
        );
    }

    @Test
    void ats02_shouldCountAliasesAsOneSectionCategory() {
        String content = """
                Nguyen Van A
                Skills
                Technical Skills
                Projects
                Academic Projects
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-02")
        );
    }

    @Test
    void ats02_shouldFailWhenNoSectionExists() {

        String content = """
                Nguyen Van A
                Java Spring Boot
                MySQL
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.FAIL,
                getSavedStatus("ATS-02")
        );
    }

    @Test
    void ats02_shouldRecognizeExperiencedProfileSections() {

        String content = """
                Work Experience
                Skills
                Education
                """;

        prepareSnapshot(
                content,
                2,
                600,
                CandidateProfile.EXPERIENCED
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-02")
        );
    }

    // =========================================================
    // ATS-03: CV LENGTH
    // =========================================================

    @Test
    void ats03_shouldPassWhenPageAndWordCountAreInRange() {

        String content = "Java Spring Boot Developer";

        prepareSnapshot(
                content,
                2,
                500,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-03")
        );
    }

    @Test
    void ats03_shouldWarnWhenOnlyOneDimensionIsInRange() {

        String content = "Java Spring Boot Developer";

        prepareSnapshot(
                content,
                3,
                500,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-03")
        );
    }

    @Test
    void ats03_shouldFailWhenBothDimensionsAreOutOfRange() {

        String content = "Java Spring Boot Developer";

        prepareSnapshot(
                content,
                4,
                100,
                CandidateProfile.EARLY_CAREER
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.FAIL,
                getSavedStatus("ATS-03")
        );
    }

    @Test
    void ats03_shouldUseUnknownProfileRange() {

        String content = "Java Spring Boot Developer";

        prepareSnapshot(
                content,
                3,
                1000,
                CandidateProfile.UNKNOWN
        );

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-03")
        );
    }

    // =========================================================
    // ATS-04: TERM RECOGNITION
    // =========================================================

    @Test
    void ats04_shouldPassWhenSkillTermIsRecognized() {

        String content = """
                Nguyen Van A
                Java Developer
                Education
                Projects
                Skills
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        Skill javaSkill = mock(Skill.class);

        when(javaSkill.getId()).thenReturn(10L);
        when(javaSkill.getName()).thenReturn("Java");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(javaSkill));

        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(10L))
                .thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-04")
        );
    }

    @Test
    void ats04_shouldRecognizeActiveSkillSynonym() {

        String content = """
                Developer
                Spring Framework
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        Skill skill = mock(Skill.class);

        when(skill.getId()).thenReturn(20L);
        when(skill.getName()).thenReturn("Spring");

        SkillSynonym synonym = mock(SkillSynonym.class);

        when(synonym.getSynonym())
                .thenReturn("Spring Framework");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(20L))
                .thenReturn(List.of(synonym));

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-04")
        );
    }

    @Test
    void ats04_shouldRecognizeHyphenatedSkillName() {
        prepareSnapshot(
                "Built backend services using Spring-Boot.",
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        Skill skill = mock(Skill.class);
        when(skill.getId()).thenReturn(25L);
        when(skill.getName()).thenReturn("Spring Boot");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));
        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(25L))
                .thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-04")
        );
    }

    @Test
    void ats04_shouldRecognizePluralApiTerm() {
        prepareSnapshot(
                "Developed REST APIs for internal services.",
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        Skill skill = mock(Skill.class);
        when(skill.getId()).thenReturn(26L);
        when(skill.getName()).thenReturn("REST API");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));
        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(26L))
                .thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.PASS,
                getSavedStatus("ATS-04")
        );
    }

    @Test
    void ats04_shouldWarnWhenNoSkillTermIsRecognized() {

        prepareSnapshot(
                "Developer with communication experience",
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        Skill skill = mock(Skill.class);

        when(skill.getId()).thenReturn(30L);
        when(skill.getName()).thenReturn("Java");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(30L))
                .thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-04")
        );
    }

    @Test
    void ats04_shouldWarnWhenDictionaryIsEmpty() {

        prepareSnapshot(
                "Developer with communication experience",
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-04")
        );

        assertTrue(
                getSavedResult("ATS-04")
                        .getExplanation()
                        .contains("chưa có dữ liệu")
        );
    }

    @Test
    void ats04_shouldNotMatchPartialSkillName() {

        prepareSnapshot(
                "JavaScript Developer",
                1,
                400,
                CandidateProfile.UNKNOWN
        );

        Skill skill = mock(Skill.class);

        when(skill.getId()).thenReturn(40L);
        when(skill.getName()).thenReturn("Java");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        when(skillSynonymRepository
                .findAllBySkill_IdOrderBySynonymAsc(40L))
                .thenReturn(List.of());

        service.evaluate(ANALYSIS_ID);

        assertEquals(
                AtsResultStatus.WARN,
                getSavedStatus("ATS-04")
        );
    }

    // =========================================================
    // IDEMPOTENCY
    // =========================================================

    @Test
    void evaluate_shouldUpdateExistingResultsInsteadOfCreatingDuplicates() {

        String content = """
                Nguyen Van A
                email@example.com
                0912345678
                Education
                Projects
                Skills
                Java
                """;

        prepareSnapshot(
                content,
                1,
                400,
                CandidateProfile.EARLY_CAREER
        );

        for (String code : List.of(
                "ATS-01",
                "ATS-02",
                "ATS-03",
                "ATS-04"
        )) {

            AtsResult existing = new AtsResult(
                    analysis,
                    code,
                    code,
                    AtsResultStatus.FAIL,
                    "Old result",
                    true
            );

            when(atsResultRepository
                    .findByAnalysis_IdAndCriterionCode(
                            ANALYSIS_ID,
                            code
                    ))
                    .thenReturn(Optional.of(existing));
        }

        service.evaluate(ANALYSIS_ID);

        verify(atsResultRepository, never())
                .save(any(AtsResult.class));

        verify(atsResultRepository, times(4))
                .findByAnalysis_IdAndCriterionCode(
                        eq(ANALYSIS_ID),
                        anyString()
                );
    }
}