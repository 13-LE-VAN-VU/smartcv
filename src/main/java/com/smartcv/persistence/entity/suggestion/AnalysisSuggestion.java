package com.smartcv.persistence.entity.suggestion;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "analysis_suggestions")
public class AnalysisSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Analysis quản lý việc ghi analysis_id.
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    /*
     * Cột scalar quản lý việc ghi analysis_skill_id.
     *
     * Cột này được phép NULL vì không phải mọi suggestion
     * đều gắn với một AnalysisSkill cụ thể.
     */
    @Column(name = "analysis_skill_id")
    private Long analysisSkillId;

    /*
     * Quan hệ AnalysisSkill sử dụng khóa ngoại ghép:
     * (analysis_id, analysis_skill_id)
     * -> (analysis_id, id).
     *
     * Quan hệ chỉ đọc, không trực tiếp ghi hai cột này.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
            @JoinColumn(
                    name = "analysis_id",
                    referencedColumnName = "analysis_id",
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "analysis_skill_id",
                    referencedColumnName = "id",
                    insertable = false,
                    updatable = false
            )
    })
    private AnalysisSkill analysisSkill;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "suggestion_type",
            nullable = false,
            columnDefinition = "ENUM('SKILL_GAP','CV_CONTENT',"
                    + "'CV_FORMAT','ATS_IMPROVEMENT')"
    )
    private SuggestionType suggestionType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "source",
            nullable = false,
            columnDefinition = "ENUM('JAVA','AI','BOTH')"
    )
    private SuggestionSource source;

    @NotBlank
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "priority",
            nullable = false,
            columnDefinition = "ENUM('HIGH','MEDIUM','LOW')"
    )
    private SuggestionPriority priority;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected AnalysisSuggestion() {
    }

    public AnalysisSuggestion(
            Analysis analysis,
            AnalysisSkill analysisSkill,
            SuggestionType suggestionType,
            SuggestionSource source,
            String content,
            SuggestionPriority priority
    ) {
        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis must not be null"
        );

        this.suggestionType = Objects.requireNonNull(
                suggestionType,
                "Suggestion type must not be null"
        );

        this.source = Objects.requireNonNull(
                source,
                "Suggestion source must not be null"
        );

        this.content = requireNonBlank(
                content,
                "Suggestion content must not be blank"
        );

        this.priority = Objects.requireNonNull(
                priority,
                "Suggestion priority must not be null"
        );

        if (analysisSkill != null) {
            validateAnalysisSkillOwnership(
                    analysis,
                    analysisSkill
            );

            if (analysisSkill.getId() == null) {
                throw new IllegalArgumentException(
                        "AnalysisSkill must be persisted before creating suggestion"
                );
            }

            this.analysisSkill = analysisSkill;
            this.analysisSkillId = analysisSkill.getId();
        }
    }

    private void validateAnalysisSkillOwnership(
            Analysis analysis,
            AnalysisSkill analysisSkill
    ) {
        Long analysisId = analysis.getId();
        Long skillAnalysisId = analysisSkill.getAnalysis().getId();

        if (analysisId == null || skillAnalysisId == null) {
            throw new IllegalArgumentException(
                    "Analysis and AnalysisSkill must be persisted"
            );
        }

        if (!analysisId.equals(skillAnalysisId)) {
            throw new IllegalArgumentException(
                    "AnalysisSkill does not belong to the given Analysis"
            );
        }
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return value;
    }
}