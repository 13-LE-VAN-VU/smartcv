package com.smartcv.persistence.entity.analysis;

import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "analysis_unrecognized_skills",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_analysis_unrecognized_analysis_normalized",
                        columnNames = {"analysis_id", "normalized_name_snapshot"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_analysis_unrecognized_discovered_skill",
                        columnList = "discovered_skill_id"
                )
        }
)
public class AnalysisUnrecognizedSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "analysis_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_analysis_unrecognized_analysis")
    )
    private Analysis analysis;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "discovered_skill_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_analysis_unrecognized_discovered_skill")
    )
    private DiscoveredSkill discoveredSkill;

    @NotNull
    @Size(max = 255)
    @Column(name = "skill_name_snapshot", nullable = false, length = 255)
    private String skillNameSnapshot;

    @NotNull
    @Size(max = 255)
    @Column(
            name = "normalized_name_snapshot",
            nullable = false,
            length = 255,
            columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin"
    )
    private String normalizedNameSnapshot;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "suggested_type",
            nullable = false,
            columnDefinition = "ENUM('HARD','SOFT','UNKNOWN')"
    )
    private SuggestedSkillType suggestedType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "source",
            nullable = false,
            columnDefinition = "ENUM('JD','CV','BOTH')"
    )
    private SkillDiscoverySource source;

    /** Giải thích ngắn do AI tạo; không lưu CV, JD hoặc evidence. */
    @Size(max = 1000)
    @Column(name = "ai_explanation", length = 1000)
    private String aiExplanation;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected AnalysisUnrecognizedSkill() {
    }

    public AnalysisUnrecognizedSkill(
            Analysis analysis,
            DiscoveredSkill discoveredSkill,
            String skillNameSnapshot,
            String normalizedNameSnapshot,
            SuggestedSkillType suggestedType,
            SkillDiscoverySource source
    ) {
        this(analysis, discoveredSkill, skillNameSnapshot,
                normalizedNameSnapshot, suggestedType, source, null);
    }

    public AnalysisUnrecognizedSkill(
            Analysis analysis,
            DiscoveredSkill discoveredSkill,
            String skillNameSnapshot,
            String normalizedNameSnapshot,
            SuggestedSkillType suggestedType,
            SkillDiscoverySource source,
            String aiExplanation
    ) {
        this.analysis = Objects.requireNonNull(
                analysis, "Analysis must not be null"
        );
        this.discoveredSkill = Objects.requireNonNull(
                discoveredSkill, "Discovered skill must not be null"
        );
        this.skillNameSnapshot = validateSnapshot(
                skillNameSnapshot, "Skill name snapshot"
        );
        this.normalizedNameSnapshot = validateSnapshot(
                normalizedNameSnapshot, "Normalized name snapshot"
        );
        this.suggestedType = Objects.requireNonNull(
                suggestedType, "Suggested type must not be null"
        );
        this.source = Objects.requireNonNull(
                source, "Discovery source must not be null"
        );
        this.aiExplanation = validateOptionalExplanation(aiExplanation);
    }

    private static String validateOptionalExplanation(String explanation) {
        if (explanation == null || explanation.isBlank()) {
            return null;
        }
        String trimmed = explanation.trim();
        if (trimmed.length() > 1000) {
            throw new IllegalArgumentException(
                    "AI explanation must not exceed 1000 characters"
            );
        }
        return trimmed;
    }

    private static String validateSnapshot(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > 255) {
            throw new IllegalArgumentException(
                    fieldName + " must not exceed 255 characters"
            );
        }
        return trimmed;
    }
}
