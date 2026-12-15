package com.smartcv.suggestion;

import com.smartcv.persistence.entity.suggestion.AnalysisSuggestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnalysisSuggestionRepository
        extends JpaRepository<AnalysisSuggestion, Long> {

    List<AnalysisSuggestion> findAllByAnalysis_IdOrderByCreatedAtDescIdDesc(
            Long analysisId
    );

    List<AnalysisSuggestion> findAllByAnalysis_IdAndAnalysisSkillId(
            Long analysisId,
            Long analysisSkillId
    );
}