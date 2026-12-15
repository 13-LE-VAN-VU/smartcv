package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.AnalysisSkillDiscoveryRun;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AnalysisSkillDiscoveryRunRepository
        extends JpaRepository<AnalysisSkillDiscoveryRun, Long> {

    Optional<AnalysisSkillDiscoveryRun> findByAnalysis_Id(Long analysisId);

    boolean existsByAnalysis_Id(Long analysisId);

    long countByStatus(SkillDiscoveryRunStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM AnalysisSkillDiscoveryRun r
            WHERE r.analysis.id = :analysisId
            """)
    Optional<AnalysisSkillDiscoveryRun> findByAnalysisIdWithLock(
            @Param("analysisId") Long analysisId
    );
}
