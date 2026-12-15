package com.smartcv.persistence.repository.skill;

import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DiscoveredSkillRepository
        extends JpaRepository<DiscoveredSkill, Long> {

    Optional<DiscoveredSkill> findByNormalizedName(String normalizedName);

    // Thống kê số đề xuất theo trạng thái cho Admin Dashboard.
    long countByStatus(DiscoveredSkillStatus status);

    boolean existsByNormalizedName(String normalizedName);

    Page<DiscoveredSkill> findAllByStatus(
            DiscoveredSkillStatus status, Pageable pageable
    );

    @EntityGraph(attributePaths = "resolvedSkill")
    @Query("""
            SELECT d FROM DiscoveredSkill d
            WHERE (:keyword IS NULL OR LOWER(d.skillName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:status IS NULL OR d.status = :status)
              AND (:suggestedType IS NULL OR d.suggestedType = :suggestedType)
            """)
    Page<DiscoveredSkill> search(
            @Param("keyword") String keyword,
            @Param("status") DiscoveredSkillStatus status,
            @Param("suggestedType") SuggestedSkillType suggestedType,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "resolvedSkill")
    @Query("SELECT d FROM DiscoveredSkill d WHERE d.id = :id")
    Optional<DiscoveredSkill> findWithResolvedSkillById(@Param("id") Long id);

    Page<DiscoveredSkill> findAllByStatusAndSuggestedType(
            DiscoveredSkillStatus status,
            SuggestedSkillType suggestedType,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT d
            FROM DiscoveredSkill d
            WHERE d.normalizedName = :normalizedName
            """)
    Optional<DiscoveredSkill> findByNormalizedNameWithLock(
            @Param("normalizedName") String normalizedName
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT d
            FROM DiscoveredSkill d
            WHERE d.id = :id
            """)
    Optional<DiscoveredSkill> findByIdWithLock(@Param("id") Long id);
}
