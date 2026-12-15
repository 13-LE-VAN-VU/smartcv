package com.smartcv.persistence.entity.skill;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "skills")
@Getter
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "type",
            nullable = false,
            columnDefinition = "ENUM('HARD','SOFT')"
    )
    private SkillType type;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            columnDefinition = "ENUM('ACTIVE','INACTIVE')"
    )
    private SkillStatus status;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Skill() {
    }

    public Skill(String name, SkillType type, String description) {
        this.name = validateName(name);
        this.type = Objects.requireNonNull(
                type, "Skill type must not be null"
        );
        this.status = SkillStatus.ACTIVE;
        this.description = description;
    }

    /**
     * Cập nhật tên, loại và mô tả kỹ năng.
     */
    public void updateInformation(
            String name,
            SkillType type,
            String description
    ) {
        this.name = validateName(name);
        this.type = Objects.requireNonNull(
                type, "Skill type must not be null"
        );
        this.description = description;
    }

    /**
     * Thay đổi trạng thái kỹ năng.
     */
    public void changeStatus(SkillStatus status) {
        this.status = Objects.requireNonNull(
                status, "Skill status must not be null"
        );
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Skill name must not be blank"
            );
        }

        String normalizedName = name.trim();

        if (normalizedName.length() > 255) {
            throw new IllegalArgumentException(
                    "Skill name must not exceed 255 characters"
            );
        }

        return normalizedName;
    }
}
