
package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTask;
import com.smartcv.persistence.entity.analysis.AnalysisTaskStatus;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.scoring.ScoreConfig;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisTaskRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnalysisFinalizationServiceTest {

    private AnalysisRepository analysisRepository;
    private AnalysisTaskRepository analysisTaskRepository;
    private AnalysisFinalizationService service;

    @BeforeEach
    void setUp() {
        analysisRepository = mock(AnalysisRepository.class);
        analysisTaskRepository = mock(AnalysisTaskRepository.class);

        service = new AnalysisFinalizationService(
                analysisRepository,
                analysisTaskRepository
        );
    }

    /**
     * Thiếu cả ba điểm kỹ năng: không được COMPLETED dù ATS có điểm.
     * TotalScore phải NULL; kết quả là PARTIAL khi có Task hữu ích.
     */
    @Test
    void shouldReturnPartialWhenAllSkillScoresAreMissing() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                null,
                null,
                null,
                bd("80.00"),
                null
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        AnalysisStatus result = service.finalizeAnalysis(10L);

        assertEquals(AnalysisStatus.PARTIAL, result);
        assertEquals(AnalysisStatus.PARTIAL, analysis.getStatus());
    }

    /**
     * Thiếu một nhóm điểm kỹ năng: không chuẩn hóa lại trọng số.
     * TotalScore phải NULL và Analysis là PARTIAL.
     */
    @Test
    void shouldReturnPartialWhenOneSkillGroupIsMissing() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                bd("80.00"),
                bd("70.00"),
                null,
                bd("90.00"),
                null
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        AnalysisStatus result = service.finalizeAnalysis(10L);

        assertEquals(AnalysisStatus.PARTIAL, result);
        assertEquals(AnalysisStatus.PARTIAL, analysis.getStatus());
    }

    /**
     * Đủ bốn điểm thành phần và TotalScore theo trọng số cố định:
     * 80*50% + 70*20% + 60*15% + 90*15% = 76.50.
     */
    @Test
    void shouldCompleteWhenAllFourScoresAndFixedWeightedTotalAreValid() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                bd("80.00"),
                bd("70.00"),
                bd("60.00"),
                bd("90.00"),
                bd("76.50")
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        AnalysisStatus result = service.finalizeAnalysis(10L);

        assertEquals(AnalysisStatus.COMPLETED, result);
        assertEquals(AnalysisStatus.COMPLETED, analysis.getStatus());
    }

    @Test
    void shouldRejectTotalScoreWhenAnyComponentIsMissing() {

        Analysis analysis = createRunningAnalysis();

        // Entity hiện cho phép cập nhật từng điểm riêng lẻ;
        // Finalization phải phát hiện TotalScore không hợp lệ.
        analysis.updateScores(
                bd("80.00"),
                bd("70.00"),
                null,
                bd("90.00"),
                bd("79.41")
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.finalizeAnalysis(10L)
        );

        assertEquals(AnalysisStatus.RUNNING, analysis.getStatus());
    }

    /**
     * Trường hợp 3:
     * Thiếu ATS và TotalScore.
     *
     * Không được COMPLETED.
     * Vì các Task hữu ích đã hoàn thành nên kết quả là PARTIAL.
     */
    @Test
    void shouldReturnPartialWhenAtsScoreIsMissing() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                bd("80.00"),
                bd("70.00"),
                null,
                null,
                null
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        AnalysisStatus result = service.finalizeAnalysis(10L);

        assertEquals(AnalysisStatus.PARTIAL, result);
        assertEquals(AnalysisStatus.PARTIAL, analysis.getStatus());
    }

    /**
     * TotalScore không khớp công thức trọng số cố định.
     * Kết quả mong đợi: ném IllegalStateException.
     */
    @Test
    void shouldThrowWhenTotalScoreDoesNotMatchFixedWeightedFormula() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                bd("80.00"),
                bd("70.00"),
                bd("60.00"),
                bd("90.00"),
                bd("80.00")
        );

        mockAnalysisAndTasks(
                analysis,
                createCompletedTasks(analysis)
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.finalizeAnalysis(10L)
        );

        assertEquals(AnalysisStatus.RUNNING, analysis.getStatus());
    }

    /**
     * Trường hợp 5:
     * Một Task cốt lõi thất bại.
     * Các Task còn lại đã kết thúc.
     *
     * Kết quả mong đợi: PARTIAL nếu còn kết quả hữu ích.
     */
    @Test
    void shouldReturnPartialWhenCoreTaskFailsButUsefulResultExists() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                null,
                null,
                null,
                bd("80.00"),
                null
        );

        List<AnalysisTask> tasks = createCompletedTasks(analysis);

        AnalysisTask failedTask = new AnalysisTask(
                analysis,
                AnalysisTaskType.SKILL_MATCHING
        );

        failedTask.start();
        failedTask.fail(
                "TEST_FAILURE",
                "Test Skill Matching failed"
        );

        tasks.removeIf(task ->
                task.getTaskType() == AnalysisTaskType.SKILL_MATCHING
        );

        tasks.add(failedTask);

        mockAnalysisAndTasks(analysis, tasks);

        AnalysisStatus result = service.finalizeAnalysis(10L);

        assertEquals(AnalysisStatus.PARTIAL, result);
        assertEquals(AnalysisStatus.PARTIAL, analysis.getStatus());
    }

    /**
     * Trường hợp 6:
     * Vẫn còn Task PENDING.
     *
     * Kết quả mong đợi: ném IllegalStateException.
     */
    @Test
    void shouldThrowWhenThereAreUnfinishedTasks() {

        Analysis analysis = createRunningAnalysis();

        analysis.updateScores(
                null,
                null,
                null,
                bd("80.00"),
                null
        );

        List<AnalysisTask> tasks = createCompletedTasks(analysis);

        AnalysisTask pendingTask = new AnalysisTask(
                analysis,
                AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
        );

        tasks.add(pendingTask);

        mockAnalysisAndTasks(analysis, tasks);

        assertThrows(
                IllegalStateException.class,
                () -> service.finalizeAnalysis(10L)
        );

        assertEquals(AnalysisStatus.RUNNING, analysis.getStatus());
    }

    /**
     * Tạo Analysis ở trạng thái RUNNING.
     */
    private Analysis createRunningAnalysis() {

        User user = new User(
                "Test User",
                "testuser",
                "test@example.com",
                "hashed-password"
        );

        Cv cv = new Cv(
                user,
                "test.pdf",
                "/tmp/test.pdf",
                100L,
                CvExtractionStatus.COMPLETED
        );

        ScoreConfig config = new ScoreConfig(
                1,
                bd("50.00"),
                bd("20.00"),
                bd("15.00"),
                bd("15.00")
        );

        Analysis analysis = new Analysis(user, cv, config);

        analysis.start();

        return analysis;
    }

    /**
     * Tạo sáu Task cốt lõi và một Task bổ sung.
     *
     * Sáu Task cốt lõi: COMPLETED.
     * Task CV_IMPROVEMENT_SUGGESTION: SKIPPED.
     */
    private List<AnalysisTask> createCompletedTasks(Analysis analysis) {

        EnumSet<AnalysisTaskType> coreTypes = EnumSet.of(
                AnalysisTaskType.CV_STATISTICS,
                AnalysisTaskType.SKILL_MATCHING,
                AnalysisTaskType.SEMANTIC_MATCHING,
                AnalysisTaskType.CONTEXT_CLASSIFICATION,
                AnalysisTaskType.ATS_EVALUATION,
                AnalysisTaskType.SCORE_CALCULATION
        );

        List<AnalysisTask> tasks = new ArrayList<>();

        for (AnalysisTaskType type : coreTypes) {

            AnalysisTask task = new AnalysisTask(analysis, type);

            task.start();
            task.complete("Test completed");

            tasks.add(task);
        }

        AnalysisTask suggestionTask = new AnalysisTask(
                analysis,
                AnalysisTaskType.CV_IMPROVEMENT_SUGGESTION
        );

        suggestionTask.skip("Test skipped");

        tasks.add(suggestionTask);

        return tasks;
    }

    /**
     * Cấu hình dữ liệu giả lập cho Repository.
     */
    private void mockAnalysisAndTasks(
            Analysis analysis,
            List<AnalysisTask> tasks
    ) {

        when(analysisRepository.findByIdWithLock(10L))
                .thenReturn(Optional.of(analysis));

        when(analysisTaskRepository
                .findAllByAnalysis_IdOrderByIdAsc(10L))
                .thenReturn(tasks);
    }

    /**
     * Tạo BigDecimal từ chuỗi.
     */
    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
