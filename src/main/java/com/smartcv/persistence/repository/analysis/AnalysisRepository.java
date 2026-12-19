package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnalysisRepository
        extends JpaRepository<Analysis, Long> {

    // Lấy danh sách phân tích của một người dùng (không phân trang).
    List<Analysis> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    // Lấy lịch sử phân tích có phân trang, mới nhất trước.
    // Nạp CV theo quan hệ to-one để tránh truy vấn riêng từng dòng.
    @EntityGraph(attributePaths = "cv")
    Page<Analysis> findAllByUser_IdOrderByCreatedAtDescIdDesc(
            Long userId,
            Pageable pageable
    );

    // Kiểm tra lượt phân tích có thuộc người dùng hay không
    boolean existsByIdAndUser_Id(Long analysisId, Long userId);

    // Tìm lượt phân tích theo ID và chủ sở hữu
    Optional<Analysis> findByIdAndUser_Id(
            Long analysisId,
            Long userId
    );

    // Đếm số lượt phân tích theo trạng thái của người dùng
    long countByUser_IdAndStatus(
            Long userId,
            AnalysisStatus status
    );

    // Tìm và khóa bản ghi Analysis để tránh nhiều luồng nhận xử lý đồng thời
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Analysis a WHERE a.id = :analysisId")
    Optional<Analysis> findByIdWithLock(
            @Param("analysisId") Long analysisId
    );

    /**
     * Lấy danh sách Analysis theo trạng thái có phân trang.
     *
     * Phục vụ AnalysisRecoveryScheduler:
     * - Tìm Analysis PENDING để đưa vào Dispatcher.
     * - Tìm Analysis RUNNING để khôi phục khi ứng dụng khởi động.
     *
     * Sắp xếp tăng dần theo createdAt và id
     * để bảo đảm thứ tự ổn định giữa các trang.
     */
    Page<Analysis> findAllByStatusOrderByCreatedAtAscIdAsc(
            AnalysisStatus status,
            Pageable pageable
    );

    /**
     * Lấy ID Analysis theo trạng thái, có phân trang.
     *
     * Chỉ truy vấn ID để giảm dữ liệu đọc từ database.
     */
    @Query("""
        SELECT a.id
        FROM Analysis a
        WHERE a.status = :status
        ORDER BY a.createdAt ASC, a.id ASC
        """)
    Page<Long> findAllIdsByStatus(
            @Param("status") AnalysisStatus status,
            Pageable pageable
    );

    /**
     * Lấy danh sách ID Analysis tiếp theo theo trạng thái.
     * Sử dụng Keyset Pagination để tránh bỏ sót bản ghi
     * khi trạng thái Analysis thay đổi trong quá trình xử lý.
     */
    @Query("""
        SELECT a.id
        FROM Analysis a
        WHERE a.status = :status
          AND a.id > :afterId
        ORDER BY a.id ASC
        """)
    List<Long> findNextIdsByStatus(
            @Param("status") AnalysisStatus status,
            @Param("afterId") Long afterId,
            Pageable pageable
    );


    /**
     * Lấy ID Analysis đủ điều kiện Skill Discovery.
     *
     * Sử dụng Keyset Pagination theo ID.
     * Bao gồm cả Analysis chưa có Discovery Run.
     */
    @Query("""
        SELECT a.id
        FROM Analysis a
        WHERE a.id >= :minAnalysisId
          AND a.id > :afterId
          AND a.status IN :statuses
        ORDER BY a.id ASC
        """)
    List<Long> findNextIdsForSkillDiscovery(
            @Param("minAnalysisId") Long minAnalysisId,
            @Param("afterId") Long afterId,
            @Param("statuses") List<AnalysisStatus> statuses,
            Pageable pageable
    );

}