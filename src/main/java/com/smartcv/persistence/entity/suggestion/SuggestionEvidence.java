package com.smartcv.persistence.entity.suggestion;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "suggestion_evidences")
public class SuggestionEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "suggestion_id", nullable = false)
    private AnalysisSuggestion suggestion;

    @NotBlank
    @Column(
            name = "evidence_text",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String evidenceText;

    @Size(max = 255)
    @Column(name = "evidence_location", length = 255)
    private String evidenceLocation;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "evidence_source",
            nullable = false,
            columnDefinition = "ENUM('CV','JD')"
    )
    private EvidenceSource evidenceSource;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected SuggestionEvidence() {
    }

    public SuggestionEvidence(
            AnalysisSuggestion suggestion,
            String evidenceText,
            String evidenceLocation,
            EvidenceSource evidenceSource
    ) {
        this.suggestion = Objects.requireNonNull(
                suggestion,
                "Suggestion must not be null"
        );

        this.evidenceText = requireNonBlank(
                evidenceText,
                "Evidence text must not be blank"
        );

        this.evidenceLocation = validateLocation(evidenceLocation);

        this.evidenceSource = Objects.requireNonNull(
                evidenceSource,
                "Evidence source must not be null"
        );
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return value;
    }

    private String validateLocation(String location) {
        if (location != null && location.length() > 255) {
            throw new IllegalArgumentException(
                    "Evidence location must not exceed 255 characters"
            );
        }

        return location;
    }
}