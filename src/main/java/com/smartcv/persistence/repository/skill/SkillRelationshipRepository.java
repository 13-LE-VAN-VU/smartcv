package com.smartcv.persistence.repository.skill;

import com.smartcv.persistence.entity.skill.SkillRelationship;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SkillRelationshipRepository extends JpaRepository<SkillRelationship, Long> {

    @EntityGraph(attributePaths = {"requiredSkill", "candidateSkill"})
    List<SkillRelationship> findAllByOrderByPriorityAscIdAsc();

    List<SkillRelationship> findAllByStatusOrderByPriorityAscIdAsc(
            SkillRelationshipStatus status
    );

    List<SkillRelationship> findAllByRequiredSkill_IdInAndCandidateSkill_IdInAndStatusOrderByPriorityAscIdAsc(
            Collection<Long> requiredSkillIds,
            Collection<Long> candidateSkillIds,
            SkillRelationshipStatus status
    );

    Optional<SkillRelationship> findByRequiredSkill_IdAndCandidateSkill_Id(
            Long requiredSkillId,
            Long candidateSkillId
    );

    boolean existsByRequiredSkill_IdAndCandidateSkill_Id(
            Long requiredSkillId,
            Long candidateSkillId
    );

    boolean existsByRequiredSkill_IdAndCandidateSkill_IdAndIdNot(
            Long requiredSkillId,
            Long candidateSkillId,
            Long excludedId
    );
}
