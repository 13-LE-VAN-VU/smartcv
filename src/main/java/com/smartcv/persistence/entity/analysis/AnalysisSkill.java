package com.smartcv.persistence.entity.analysis;

import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillType;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.Objects;

@Getter
@Entity
@Table(
        name = "analysis_skills",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_analysis_skills_analysis_skill",
                        columnNames = {"analysis_id", "skill_id"}
                ),
                @UniqueConstraint(
                        name = "uk_analysis_skills_analysis_id_id",
                        columnNames = {"analysis_id", "id"}
                )
        }
)
public class AnalysisSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @Column(name = "skill_name_snapshot", nullable = false, length = 255)
    private String skillNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "skill_type_snapshot",
            nullable = false,
            columnDefinition = "ENUM('HARD','SOFT')"
    )
    private SkillType skillTypeSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "requirement",
            nullable = false,
            columnDefinition = "ENUM('REQUIRED','PREFERRED','UNKNOWN')"
    )
    private SkillRequirement requirement;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "context",
            nullable = false,
            columnDefinition = "ENUM('USED','MENTIONED','LEARNING','UNKNOWN')"
    )
    private SkillContext context;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "match_status",
            nullable = false,
            columnDefinition = "ENUM('MATCHED','RELATED','MISSING')"
    )
    private SkillMatchStatus matchStatus;

    @Column(name = "evidence_text", columnDefinition = "TEXT")
    private String evidenceText;

    @Column(name = "evidence_location", length = 255)
    private String evidenceLocation;

    // Semantic Matching fields

    @Column(name = "related_skill_name", length = 255)
    private String relatedSkillName;

    @Column(name = "relation_reason", columnDefinition = "TEXT")
    private String relationReason;

    protected AnalysisSkill() {
    }

    public AnalysisSkill(
            Analysis analysis,
            Skill skill,
            SkillRequirement requirement,
            SkillContext context,
            SkillMatchStatus matchStatus,
            String evidenceText,
            String evidenceLocation
    ) {
        this.analysis = Objects.requireNonNull(
                analysis, "Analysis must not be null"
        );

        this.skill = Objects.requireNonNull(
                skill, "Skill must not be null"
        );

        this.skillNameSnapshot = Objects.requireNonNull(
                skill.getName(), "Skill name must not be null"
        );

        this.skillTypeSnapshot = Objects.requireNonNull(
                skill.getType(), "Skill type must not be null"
        );

        this.requirement = Objects.requireNonNull(
                requirement, "Requirement must not be null"
        );

        this.context = Objects.requireNonNull(
                context, "Context must not be null"
        );

        applyMatchResult(
                matchStatus,
                evidenceText,
                evidenceLocation,
                null,
                null
        );
    }

    public void updateRequirement(SkillRequirement requirement) {
        this.requirement = Objects.requireNonNull(
                requirement, "Requirement must not be null"
        );
    }

    public void updateContext(SkillContext context) {
        this.context = Objects.requireNonNull(
                context, "Context must not be null"
        );
    }

    /**
     * Updates deterministic matching results.
     *
     * This method is used by SkillMatchingTaskHandler.
     * It clears previous semantic matching information.
     */
    public void updateMatchResult(
            SkillMatchStatus matchStatus,
            String evidenceText,
            String evidenceLocation
    ) {
        applyMatchResult(
                matchStatus,
                evidenceText,
                evidenceLocation,
                null,
                null
        );
    }

    /**
     * Updates semantic matching results.
     *
     * Java must verify the candidate and evidence before calling this method.
     */
    public void updateSemanticMatchResult(
            String relatedSkillName,
            String relationReason,
            String evidenceText,
            String evidenceLocation
    ) {
        applyMatchResult(
                SkillMatchStatus.RELATED,
                evidenceText,
                evidenceLocation,
                relatedSkillName,
                relationReason
        );
    }

    private void applyMatchResult(
            SkillMatchStatus matchStatus,
            String evidenceText,
            String evidenceLocation,
            String relatedSkillName,
            String relationReason
    ) {
        Objects.requireNonNull(
                matchStatus, "Match status must not be null"
        );

        if (matchStatus == SkillMatchStatus.MISSING) {
            if (evidenceText != null || evidenceLocation != null) {
                throw new IllegalArgumentException(
                        "MISSING skill must not have evidence"
                );
            }

            if (relatedSkillName != null || relationReason != null) {
                throw new IllegalArgumentException(
                        "MISSING skill must not have semantic matching information"
                );
            }
        }

        if (matchStatus == SkillMatchStatus.RELATED) {
            requireNonBlank(
                    relatedSkillName,
                    "RELATED skill must have a related skill name"
            );

            requireNonBlank(
                    relationReason,
                    "RELATED skill must have a relation reason"
            );

            requireNonBlank(
                    evidenceText,
                    "RELATED skill must have evidence text"
            );

            requireNonBlank(
                    evidenceLocation,
                    "RELATED skill must have evidence location"
            );
        }

        if (matchStatus == SkillMatchStatus.MATCHED
                && (relatedSkillName != null || relationReason != null)) {
            throw new IllegalArgumentException(
                    "MATCHED skill must not have semantic matching information"
            );
        }

        this.matchStatus = matchStatus;
        this.evidenceText = evidenceText;
        this.evidenceLocation = evidenceLocation;
        this.relatedSkillName = relatedSkillName;
        this.relationReason = relationReason;
    }

    private void requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
