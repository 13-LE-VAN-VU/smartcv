package com.smartcv.persistence.repository.skill;

import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    /** Tìm kiếm và lọc Skill cho màn hình quản trị. */
    @Query("""
            SELECT s FROM Skill s
            WHERE (:keyword IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:status IS NULL OR s.status = :status)
              AND (:type IS NULL OR s.type = :type)
            """)
    Page<Skill> search(
            @Param("keyword") String keyword,
            @Param("status") SkillStatus status,
            @Param("type") SkillType type,
            Pageable pageable
    );

    // Tìm các kỹ năng theo tên.
    List<Skill> findAllByNameIgnoreCase(String name);

    // Lấy kỹ năng theo trạng thái.
    List<Skill> findAllByStatusOrderByNameAsc(
            SkillStatus status
    );

    // Lấy kỹ năng theo loại.
    List<Skill> findAllByTypeOrderByNameAsc(
            SkillType type
    );

    // Lấy kỹ năng theo trạng thái và loại.
    List<Skill> findAllByStatusAndTypeOrderByNameAsc(
            SkillStatus status,
            SkillType type
    );

    // Thống kê Dashboard Admin.
    long countByType(SkillType type);

    long countByStatus(SkillStatus status);

    // Kiểm tra kỹ năng có tồn tại và đang ACTIVE hay không.
    boolean existsByIdAndStatus(
            Long id,
            SkillStatus status
    );
}
