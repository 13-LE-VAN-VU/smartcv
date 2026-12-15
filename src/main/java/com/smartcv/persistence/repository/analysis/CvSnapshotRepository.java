
package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.CvSnapshot;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CvSnapshotRepository
        extends JpaRepository<CvSnapshot, Long> {

    // Tìm Snapshot theo Analysis
    Optional<CvSnapshot> findByAnalysis_Id(Long analysisId);

    // Kiểm tra Analysis đã có Snapshot chưa
    boolean existsByAnalysis_Id(Long analysisId);
}
