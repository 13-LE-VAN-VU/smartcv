
package com.smartcv.persistence.repository.audit;

import com.smartcv.persistence.entity.audit.ApiLog;
import com.smartcv.persistence.entity.audit.ApiLogStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApiLogRepository extends JpaRepository<ApiLog, Long> {

    List<ApiLog> findAllByAnalysis_IdOrderByRequestTimeDesc(
            Long analysisId
    );

    List<ApiLog> findAllByAnalysisTask_IdOrderByRequestTimeDesc(
            Long analysisTaskId
    );

    long countByAnalysis_IdAndStatus(
            Long analysisId,
            ApiLogStatus status
    );
}
