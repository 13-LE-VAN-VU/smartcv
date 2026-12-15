package com.smartcv.persistence.entity.skill;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "discovered_skills",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_discovered_skills_normalized_name",
                        columnNames = "normalized_name"
                )
        },
        indexes = {
                @Index(
                        name = "idx_discovered_skills_status_type",
                        columnList = "status, suggested_type"
                ),
                @Index(
                        name = "idx_discovered_skills_occurrence",
                        columnList = "occurrence_count"
                ),
                @Index(
                        name = "idx_discovered_skills_last_seen",
                        columnList = "last_seen_at"
                ),
                @Index(
                        name = "idx_discovered_skills_resolved",
                        columnList = "resolved_skill_id"
                )
        }
)
public class DiscoveredSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(name = "skill_name", nullable = false, length = 255)
    private String skillName;

    @NotBlank
    @Size(max = 255)
    @Column(
            name = "normalized_name",
            nullable = false,
            length = 255,
            columnDefinition = "VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin"
    )
    private String normalizedName;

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
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('PENDING','APPROVED','REJECTED','MERGED')"
    )
    private DiscoveredSkillStatus status = DiscoveredSkillStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "resolved_skill_id",
            foreignKey = @ForeignKey(name = "fk_discovered_skills_resolved_skill")
    )
    private Skill resolvedSkill;

    @NotNull
    @Positive
    @Column(name = "occurrence_count", nullable = false)
    private Long occurrenceCount = 1L;

    @NotNull
    @Column(name = "first_seen_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime firstSeenAt;

    @NotNull
    @Column(name = "last_seen_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime lastSeenAt;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "DATETIME(3)")
    private LocalDateTime updatedAt;

    @Size(max = 1000)
    @Column(name = "review_note", length = 1000)
    private String reviewNote;

    protected DiscoveredSkill() {
    }

    public DiscoveredSkill(
            String skillName,
            String normalizedName,
            SuggestedSkillType suggestedType,
            LocalDateTime firstSeenAt
    ) {
        this.skillName = validateText(skillName, 255, "Skill name");
        this.normalizedName = validateText(
                normalizedName, 255, "Normalized name"
        );
        this.suggestedType = Objects.requireNonNull(
                suggestedType, "Suggested type must not be null"
        );
        this.firstSeenAt = Objects.requireNonNull(
                firstSeenAt, "First seen time must not be null"
        );
        this.lastSeenAt = firstSeenAt;
        this.occurrenceCount = 1L;
        this.status = DiscoveredSkillStatus.PENDING;
    }

    /** Ghi nhận lần xuất hiện mới; đề xuất bị từ chối sẽ được mở lại. */
    public void recordOccurrence(LocalDateTime occurredAt) {
        Objects.requireNonNull(occurredAt, "Occurrence time must not be null");
        this.occurrenceCount = Math.addExact(this.occurrenceCount, 1L);
        this.lastSeenAt = occurredAt;

        if (this.status == DiscoveredSkillStatus.REJECTED) {
            this.status = DiscoveredSkillStatus.PENDING;
            this.reviewNote = null;
        }
    }

    public void approve(Skill skill, String reviewNote) {
        requirePending();
        this.resolvedSkill = Objects.requireNonNull(
                skill, "Resolved skill must not be null"
        );
        this.status = DiscoveredSkillStatus.APPROVED;
        this.reviewNote = validateOptionalNote(reviewNote);
    }

    public void mergeInto(Skill existingSkill, String reviewNote) {
        requirePending();
        this.resolvedSkill = Objects.requireNonNull(
                existingSkill, "Existing skill must not be null"
        );
        this.status = DiscoveredSkillStatus.MERGED;
        this.reviewNote = validateOptionalNote(reviewNote);
    }

    public void reject(String reviewNote) {
        requirePending();
        this.resolvedSkill = null;
        this.status = DiscoveredSkillStatus.REJECTED;
        this.reviewNote = validateOptionalNote(reviewNote);
    }

    private void requirePending() {
        if (this.status != DiscoveredSkillStatus.PENDING) {
            throw new IllegalStateException(
                    "Only PENDING discovered skills can be moderated"
            );
        }
    }

    private static String validateOptionalNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.length() > 1000) {
            throw new IllegalArgumentException(
                    "Review note must not exceed 1000 characters"
            );
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String validateText(
            String value, int maxLength, String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " must not exceed " + maxLength + " characters"
            );
        }
        return trimmed;
    }
}
