
package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.JdSnapshot;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JdSnapshotRepository
        extends JpaRepository<JdSnapshot, Long> {

    // Tìm JD Snapshot theo Analysis
    Optional<JdSnapshot> findByAnalysis_Id(Long analysisId);

    // Kiểm tra Analysis đã có JD Snapshot chưa
    boolean existsByAnalysis_Id(Long analysisId);

    // Lấy JD Snapshot cho nhiều Analysis để tránh truy vấn lặp từng dòng.
    List<JdSnapshot> findAllByAnalysis_IdIn(Collection<Long> analysisIds);
}
