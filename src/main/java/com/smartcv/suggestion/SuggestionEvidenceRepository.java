package com.smartcv.suggestion;

import com.smartcv.persistence.entity.suggestion.SuggestionEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SuggestionEvidenceRepository
        extends JpaRepository<SuggestionEvidence, Long> {

    List<SuggestionEvidence> findAllBySuggestion_IdOrderByCreatedAtAscIdAsc(
            Long suggestionId
    );
}