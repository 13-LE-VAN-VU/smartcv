package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnalysisSkillRepository
        extends JpaRepository<AnalysisSkill, Long> {

    List<AnalysisSkill> findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(
            Long analysisId
    );

    Optional<AnalysisSkill> findByAnalysis_IdAndSkill_Id(
            Long analysisId,
            Long skillId
    );

    boolean existsByAnalysis_IdAndSkill_Id(
            Long analysisId,
            Long skillId
    );

    long countByAnalysis_IdAndMatchStatus(
            Long analysisId,
            SkillMatchStatus matchStatus
    );

    List<AnalysisSkill> findAllByAnalysis_IdAndMatchStatus(
            Long analysisId,
            SkillMatchStatus matchStatus
    );
}
