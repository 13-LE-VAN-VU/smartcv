
package com.smartcv.persistence.entity.ats;

import com.smartcv.persistence.entity.analysis.Analysis;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.Objects;

@Getter
@Entity
@Table(
        name = "ats_results",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_ats_analysis_criterion",
                        columnNames = {"analysis_id", "criterion_code"}
                )
        }
)
public class AtsResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    @NotBlank
    @Size(max = 50)
    @Column(name = "criterion_code", nullable = false, length = 50)
    private String criterionCode;

    @NotBlank
    @Size(max = 255)
    @Column(
            name = "criterion_name_snapshot",
            nullable = false,
            length = 255
    )
    private String criterionNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "result",
            nullable = false,
            columnDefinition = "ENUM('PASS','WARN','FAIL')"
    )
    private AtsResultStatus result;

    @Column(name = "explanation", columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "is_required", nullable = false)
    private Boolean required;

    protected AtsResult() {
    }

    public AtsResult(
            Analysis analysis,
            String criterionCode,
            String criterionNameSnapshot,
            AtsResultStatus result,
            String explanation,
            Boolean required
    ) {
        this.analysis = Objects.requireNonNull(
                analysis, "Analysis must not be null"
        );

        this.criterionCode = validateText(
                criterionCode, 50, "Criterion code"
        );

        this.criterionNameSnapshot = validateText(
                criterionNameSnapshot, 255, "Criterion name"
        );

        this.result = Objects.requireNonNull(
                result, "Result must not be null"
        );

        this.explanation = explanation;

        this.required = Objects.requireNonNull(
                required, "Required must not be null"
        );
    }

    public void updateResult(
            AtsResultStatus result,
            String explanation
    ) {
        this.result = Objects.requireNonNull(
                result, "Result must not be null"
        );

        this.explanation = explanation;
    }

    private static String validateText(
            String value,
            int maxLength,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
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
