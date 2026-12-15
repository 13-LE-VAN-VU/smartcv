package com.smartcv.persistence.repository.skill;

import com.smartcv.persistence.entity.skill.SkillSynonym;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkillSynonymRepository
        extends JpaRepository<SkillSynonym, Long> {

    @EntityGraph(attributePaths = "skill")
    List<SkillSynonym> findAllBySkill_IdOrderBySynonymAsc(
            Long skillId
    );

    Optional<SkillSynonym> findByNormalizedValue(
            String normalizedValue
    );

    boolean existsByNormalizedValue(String normalizedValue);

    boolean existsByNormalizedValueAndIdNot(
            String normalizedValue,
            Long id
    );
}
