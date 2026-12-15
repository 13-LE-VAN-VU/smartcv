package com.smartcv.persistence.repository.audit;

import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AdminLogRepository
        extends JpaRepository<AdminLog, Long> {

    // Lấy lịch sử thao tác của một quản trị viên.
    List<AdminLog> findAllByActor_IdOrderByCreatedAtDesc(
            Long actorId
    );

    // Lấy lịch sử tác động đến một đối tượng cụ thể.
    List<AdminLog> findAllByTargetTypeAndTargetIdOrderByCreatedAtDesc(
            AdminLogTargetType targetType,
            Long targetId
    );

    /**
     * Lịch sử kiểm duyệt AI Skill Suggestions. Chỉ lấy ba action type
     * được AdminDiscoveredSkillService ghi nhận; không trộn CRUD Skill.
     */
    @EntityGraph(attributePaths = "actor")
    @Query(
            value = """
                    SELECT log
                    FROM AdminLog log
                    WHERE log.targetType = :targetType
                      AND log.actionType IN :allowedActions
                      AND (:actionType IS NULL OR log.actionType = :actionType)
                      AND (:actorKeyword IS NULL
                           OR LOWER(log.actor.username) LIKE LOWER(CONCAT('%', :actorKeyword, '%'))
                           OR LOWER(COALESCE(log.actor.fullName, '')) LIKE LOWER(CONCAT('%', :actorKeyword, '%')))
                      AND (:skillKeyword IS NULL
                           OR LOWER(log.targetNameSnapshot) LIKE LOWER(CONCAT('%', :skillKeyword, '%')))
                      AND (:fromTime IS NULL OR log.createdAt >= :fromTime)
                      AND (:toTimeExclusive IS NULL OR log.createdAt < :toTimeExclusive)
                      AND (:result IS NULL OR log.result = :result)
                    """,
            countQuery = """
                    SELECT COUNT(log)
                    FROM AdminLog log
                    WHERE log.targetType = :targetType
                      AND log.actionType IN :allowedActions
                      AND (:actionType IS NULL OR log.actionType = :actionType)
                      AND (:actorKeyword IS NULL
                           OR LOWER(log.actor.username) LIKE LOWER(CONCAT('%', :actorKeyword, '%'))
                           OR LOWER(COALESCE(log.actor.fullName, '')) LIKE LOWER(CONCAT('%', :actorKeyword, '%')))
                      AND (:skillKeyword IS NULL
                           OR LOWER(log.targetNameSnapshot) LIKE LOWER(CONCAT('%', :skillKeyword, '%')))
                      AND (:fromTime IS NULL OR log.createdAt >= :fromTime)
                      AND (:toTimeExclusive IS NULL OR log.createdAt < :toTimeExclusive)
                      AND (:result IS NULL OR log.result = :result)
                    """
    )
    Page<AdminLog> searchDiscoveredSkillReviewHistory(
            @Param("targetType") AdminLogTargetType targetType,
            @Param("allowedActions") List<String> allowedActions,
            @Param("actionType") String actionType,
            @Param("actorKeyword") String actorKeyword,
            @Param("skillKeyword") String skillKeyword,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTimeExclusive") LocalDateTime toTimeExclusive,
            @Param("result") AdminLogResult result,
            Pageable pageable
    );

    /** Thống kê số lượt APPROVE/REJECT/MERGE theo ngày. */
    @Query(
            value = """
                    SELECT DATE(created_at) AS activityDate,
                           action_type AS actionType,
                           COUNT(*) AS total
                    FROM admin_logs
                    WHERE target_type = 'DISCOVERED_SKILL'
                      AND action_type IN (
                          'APPROVE_DISCOVERED_SKILL',
                          'REJECT_DISCOVERED_SKILL',
                          'MERGE_DISCOVERED_SKILL'
                      )
                      AND created_at >= :fromTime
                      AND created_at < :toTimeExclusive
                    GROUP BY DATE(created_at), action_type
                    ORDER BY DATE(created_at), action_type
                    """,
            nativeQuery = true
    )
    List<AdminReviewActivityProjection> countDiscoveredSkillReviewActionsByDay(
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTimeExclusive") LocalDateTime toTimeExclusive
    );

    // Đếm số thao tác theo kết quả thực hiện.
    long countByActor_IdAndResult(
            Long actorId,
            AdminLogResult result
    );
}