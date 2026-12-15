package com.smartcv.persistence.repository.scoring;

import com.smartcv.persistence.entity.scoring.ScoreConfig;
import com.smartcv.persistence.entity.scoring.ScoreConfigStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface ScoreConfigRepository
        extends JpaRepository<ScoreConfig, Long> {

    // Tìm cấu hình theo phiên bản
    Optional<ScoreConfig> findByVersion(Integer version);

    // Kiểm tra phiên bản đã tồn tại
    boolean existsByVersion(Integer version);

    // Lấy cấu hình theo trạng thái
    Optional<ScoreConfig> findByStatus(ScoreConfigStatus status);

    // Lấy danh sách cấu hình theo trạng thái
    List<ScoreConfig> findAllByStatusOrderByVersionDesc(
            ScoreConfigStatus status
    );

    // Lấy phiên bản mới nhất
    Optional<ScoreConfig> findTopByOrderByVersionDesc();

    // Khóa bản ghi khi thực hiện thao tác chuyển cấu hình ACTIVE
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ScoreConfig> findWithLockByStatus(
            ScoreConfigStatus status
    );
}