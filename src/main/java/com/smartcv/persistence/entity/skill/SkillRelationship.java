package com.smartcv.persistence.entity.skill;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "skill_relationships",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_skill_relationship_pair",
                columnNames = {"required_skill_id", "candidate_skill_id"}
        ),
        indexes = {
                @Index(name = "idx_skill_relationship_required", columnList = "required_skill_id"),
                @Index(name = "idx_skill_relationship_candidate", columnList = "candidate_skill_id"),
                @Index(name = "idx_skill_relationship_status_priority", columnList = "status, priority")
        }
)
public class SkillRelationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Kỹ năng được yêu cầu trong JD. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "required_skill_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_skill_relationship_required"))
    private Skill requiredSkill;

    /** Kỹ năng có bằng chứng xuất hiện trong CV. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_skill_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_skill_relationship_candidate"))
    private Skill candidateSkill;

    @Column(name = "relationship_type", nullable = false, length = 50)
    private String relationshipType;

    @Column(name = "rationale", nullable = false, columnDefinition = "TEXT")
    private String rationale;

    /** Số nhỏ hơn có độ ưu tiên cao hơn. */
    @Column(name = "priority", nullable = false)
    private Short priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false,
            columnDefinition = "ENUM('ACTIVE','INACTIVE')")
    private SkillRelationshipStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false,
            columnDefinition = "DATETIME(3)")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime updatedAt;

    protected SkillRelationship() {
    }

    public SkillRelationship(
            Skill requiredSkill,
            Skill candidateSkill,
            String relationshipType,
            String rationale,
            Integer priority
    ) {
        this.requiredSkill = Objects.requireNonNull(requiredSkill);
        this.candidateSkill = Objects.requireNonNull(candidateSkill);
        validatePair(requiredSkill, candidateSkill);
        updateDetails(relationshipType, rationale, priority);
        this.status = SkillRelationshipStatus.ACTIVE;
    }

    public void updateDetails(String relationshipType, String rationale, Integer priority) {
        this.relationshipType = validateText(relationshipType, 50, "Relationship type");
        this.rationale = validateText(rationale, 2000, "Rationale");
        if (priority == null || priority < 1 || priority > 10000) {
            throw new IllegalArgumentException("Priority must be between 1 and 10000");
        }
        this.priority = priority.shortValue();
    }

    public void changeStatus(SkillRelationshipStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    private static void validatePair(Skill required, Skill candidate) {
        if (required == candidate
                || (required.getId() != null && required.getId().equals(candidate.getId()))) {
            throw new IllegalArgumentException("A skill cannot be related to itself");
        }
        if (required.getType() != SkillType.HARD || candidate.getType() != SkillType.HARD) {
            throw new IllegalArgumentException("Only HARD skills can form semantic relationships");
        }
    }

    private static String validateText(String value, int maxLength, String field) {
        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new IllegalArgumentException(field + " is required and must not exceed " + maxLength + " characters");
        }
        return value.trim();
    }
}
