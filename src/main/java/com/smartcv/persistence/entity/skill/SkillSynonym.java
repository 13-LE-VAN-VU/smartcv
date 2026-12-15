package com.smartcv.persistence.entity.skill;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;

@Getter
@Entity
@Table(
        name = "skill_synonyms",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_skill_synonyms_normalized",
                        columnNames = "normalized_value"
                )
        },
        indexes = {
                @Index(
                        name = "idx_skill_synonyms_skill",
                        columnList = "skill_id"
                )
        }
)
public class SkillSynonym {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @NotBlank
    @Size(max = 255)
    @Column(name = "synonym", nullable = false, length = 255)
    private String synonym;

    @NotBlank
    @Size(max = 255)
    @Column(name = "normalized_value", nullable = false, length = 255)
    private String normalizedValue;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected SkillSynonym() {
    }

    public SkillSynonym(Skill skill, String synonym) {
        this.skill = Objects.requireNonNull(
                skill, "Skill must not be null"
        );

        updateSynonym(synonym);
    }

    public void updateSynonym(String synonym) {
        if (synonym == null || synonym.isBlank()) {
            throw new IllegalArgumentException(
                    "Synonym must not be blank"
            );
        }

        String trimmed = synonym.trim();

        if (trimmed.length() > 255) {
            throw new IllegalArgumentException(
                    "Synonym must not exceed 255 characters"
            );
        }

        this.synonym = trimmed;
        this.normalizedValue = normalize(trimmed);
    }

    private static String normalize(String value) {
        return value
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
