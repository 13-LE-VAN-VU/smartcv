
package com.smartcv.persistence.repository.ats;

import com.smartcv.persistence.entity.ats.AtsResult;
import com.smartcv.persistence.entity.ats.AtsResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AtsResultRepository
        extends JpaRepository<AtsResult, Long> {

    List<AtsResult> findAllByAnalysis_IdOrderByCriterionCodeAsc(
            Long analysisId
    );

    Optional<AtsResult> findByAnalysis_IdAndCriterionCode(
            Long analysisId,
            String criterionCode
    );

    boolean existsByAnalysis_IdAndCriterionCode(
            Long analysisId,
            String criterionCode
    );

    long countByAnalysis_IdAndResult(
            Long analysisId,
            AtsResultStatus result
    );
}
