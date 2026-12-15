
package com.smartcv.persistence.entity.analysis;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;

import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "jd_snapshots")
@Getter
public class JdSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Mỗi Analysis chỉ có một JD Snapshot
    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "analysis_id",
            nullable = false,
            unique = true
    )
    private Analysis analysis;

    // Vị trí công việc
    @NotBlank
    @Size(max = 255)
    @Column(name = "job_title", nullable = false, length = 255)
    private String jobTitle;

    // Nội dung Job Description
    @NotBlank
    @Column(name = "jd_content", nullable = false, columnDefinition = "LONGTEXT")
    private String jdContent;

    // Thời điểm tạo Snapshot
    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false,
            columnDefinition = "DATETIME(3)"
    )
    private LocalDateTime createdAt;

    protected JdSnapshot() {
    }

    public JdSnapshot(
            Analysis analysis,
            String jobTitle,
            String jdContent) {

        this.analysis = Objects.requireNonNull(
                analysis,
                "Analysis không được null"
        );

        if (jobTitle == null || jobTitle.isBlank()) {
            throw new IllegalArgumentException(
                    "Job Title không được để trống"
            );
        }

        if (jobTitle.length() > 255) {
            throw new IllegalArgumentException(
                    "Job Title không được vượt quá 255 ký tự"
            );
        }

        if (jdContent == null || jdContent.isBlank()) {
            throw new IllegalArgumentException(
                    "JD Content không được để trống"
            );
        }

        this.jobTitle = jobTitle.trim();
        this.jdContent = jdContent;
    }
}
