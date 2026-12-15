
package com.smartcv.persistence.repository.cv;

import com.smartcv.persistence.entity.cv.Cv;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CvRepository extends JpaRepository<Cv, Long> {

    /**
     * Lấy danh sách CV của một User.
     */
    List<Cv> findAllByUser_IdOrderByUploadedAtDesc(Long userId);

    /**
     * Tìm CV theo ID và User sở hữu.
     * Hỗ trợ kiểm tra quyền truy cập CV ở tầng Service.
     */
    Optional<Cv> findByIdAndUser_Id(Long cvId, Long userId);

    /**
     * Kiểm tra CV có thuộc User hay không.
     */
    boolean existsByIdAndUser_Id(Long cvId, Long userId);
}
