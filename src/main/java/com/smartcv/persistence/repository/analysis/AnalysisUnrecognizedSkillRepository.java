package com.smartcv.persistence.repository.analysis;

import com.smartcv.persistence.entity.analysis.AnalysisUnrecognizedSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface AnalysisUnrecognizedSkillRepository
        extends JpaRepository<AnalysisUnrecognizedSkill, Long> {

    List<AnalysisUnrecognizedSkill>
    findAllByAnalysis_IdOrderByCreatedAtAscIdAsc(Long analysisId);

    boolean existsByAnalysis_IdAndNormalizedNameSnapshot(
            Long analysisId, String normalizedNameSnapshot
    );

    long countByDiscoveredSkill_Id(Long discoveredSkillId);

    @EntityGraph(attributePaths = "analysis")
    List<AnalysisUnrecognizedSkill>
    findAllByDiscoveredSkill_IdOrderByCreatedAtAscIdAsc(Long discoveredSkillId);
}
