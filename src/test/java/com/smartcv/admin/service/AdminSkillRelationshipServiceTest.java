package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillRelationship;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.SkillRelationshipRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminSkillRelationshipServiceTest {

    private static final Long ADMIN_ID = 7L;
    private static final Long REQUIRED_ID = 11L;
    private static final Long CANDIDATE_ID = 12L;
    private static final Long RELATIONSHIP_ID = 91L;

    @Mock private SkillRelationshipRepository relationshipRepository;
    @Mock private SkillRepository skillRepository;
    @Mock private UserRepository userRepository;
    @Mock private AdminLogRepository adminLogRepository;

    private AdminSkillRelationshipService service;
    private User admin;
    private Skill required;
    private Skill candidate;

    @BeforeEach
    void setUp() {
        service = new AdminSkillRelationshipService(
                relationshipRepository,
                skillRepository,
                userRepository,
                adminLogRepository,
                new ObjectMapper()
        );
        admin = mock(User.class);
        required = skill(REQUIRED_ID, "Java", SkillStatus.ACTIVE);
        candidate = skill(CANDIDATE_ID, "Spring Boot", SkillStatus.ACTIVE);
        lenient().when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
    }

    @Test
    void createShouldPersistRelationshipAndAuditLog() {
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(CANDIDATE_ID)).thenReturn(Optional.of(candidate));
        when(relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_Id(
                REQUIRED_ID, CANDIDATE_ID
        )).thenReturn(false);
        when(relationshipRepository.saveAndFlush(any(SkillRelationship.class)))
                .thenAnswer(invocation -> {
                    SkillRelationship saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", RELATIONSHIP_ID);
                    return saved;
                });

        SkillRelationship result = service.create(
                ADMIN_ID, REQUIRED_ID, CANDIDATE_ID,
                "RELATED_TO", "Spring Boot belongs to the Java ecosystem.", 10
        );

        assertEquals(RELATIONSHIP_ID, result.getId());
        assertEquals(required, result.getRequiredSkill());
        assertEquals(candidate, result.getCandidateSkill());
        assertEquals(SkillRelationshipStatus.ACTIVE, result.getStatus());

        ArgumentCaptor<AdminLog> captor = ArgumentCaptor.forClass(AdminLog.class);
        verify(adminLogRepository).save(captor.capture());
        assertEquals(AdminLogTargetType.SKILL_RELATIONSHIP, captor.getValue().getTargetType());
        assertEquals("CREATE", captor.getValue().getActionType());
        assertNotNull(captor.getValue().getNewValue());
    }

    @Test
    void createShouldRejectDuplicateDirectedPair() {
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(CANDIDATE_ID)).thenReturn(Optional.of(candidate));
        when(relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_Id(
                REQUIRED_ID, CANDIDATE_ID
        )).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.create(
                        ADMIN_ID, REQUIRED_ID, CANDIDATE_ID,
                        "RELATED_TO", "Rationale", 1
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(relationshipRepository, never()).saveAndFlush(any());
        verify(adminLogRepository, never()).save(any());
    }

    @Test
    void createShouldRejectInactiveSkill() {
        Skill inactive = skill(CANDIDATE_ID, "Spring Boot", SkillStatus.INACTIVE);
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(CANDIDATE_ID)).thenReturn(Optional.of(inactive));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.create(
                        ADMIN_ID, REQUIRED_ID, CANDIDATE_ID,
                        "RELATED_TO", "Rationale", 1
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(relationshipRepository, never()).saveAndFlush(any());
    }

    @Test
    void createShouldRejectSelfRelationship() {
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.create(
                        ADMIN_ID, REQUIRED_ID, REQUIRED_ID,
                        "RELATED_TO", "Rationale", 1
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(relationshipRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateShouldPersistNewDetailsAndAuditSnapshots() {
        SkillRelationship relationship = relationship();
        when(relationshipRepository.findById(RELATIONSHIP_ID)).thenReturn(Optional.of(relationship));
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(CANDIDATE_ID)).thenReturn(Optional.of(candidate));
        when(relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_IdAndIdNot(
                REQUIRED_ID, CANDIDATE_ID, RELATIONSHIP_ID
        )).thenReturn(false);
        when(relationshipRepository.saveAndFlush(relationship)).thenReturn(relationship);

        service.update(
                ADMIN_ID, RELATIONSHIP_ID, REQUIRED_ID, CANDIDATE_ID,
                "BUILT_ON", "Updated approved rationale.", 3
        );

        assertEquals("BUILT_ON", relationship.getRelationshipType());
        assertEquals("Updated approved rationale.", relationship.getRationale());
        assertEquals(Short.valueOf((short) 3), relationship.getPriority());

        ArgumentCaptor<AdminLog> captor = ArgumentCaptor.forClass(AdminLog.class);
        verify(adminLogRepository).save(captor.capture());
        assertEquals("UPDATE", captor.getValue().getActionType());
        assertNotNull(captor.getValue().getOldValue());
        assertNotNull(captor.getValue().getNewValue());
    }

    @Test
    void updateShouldRejectChangingTheRelationshipPair() {
        Skill otherCandidate = skill(13L, "Docker", SkillStatus.ACTIVE);
        SkillRelationship relationship = relationship();
        when(relationshipRepository.findById(RELATIONSHIP_ID)).thenReturn(Optional.of(relationship));
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(13L)).thenReturn(Optional.of(otherCandidate));
        when(relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_IdAndIdNot(
                REQUIRED_ID, 13L, RELATIONSHIP_ID
        )).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.update(
                        ADMIN_ID, RELATIONSHIP_ID, REQUIRED_ID, 13L,
                        "RELATED_TO", "Rationale", 1
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(relationshipRepository, never()).saveAndFlush(any());
        verify(adminLogRepository, never()).save(any());
    }

    @Test
    void activateShouldRevalidateBothSkills() {
        SkillRelationship relationship = relationship();
        Skill inactiveCandidate = skill(CANDIDATE_ID, "Spring Boot", SkillStatus.INACTIVE);
        when(relationshipRepository.findById(RELATIONSHIP_ID)).thenReturn(Optional.of(relationship));
        when(skillRepository.findById(REQUIRED_ID)).thenReturn(Optional.of(required));
        when(skillRepository.findById(CANDIDATE_ID)).thenReturn(Optional.of(inactiveCandidate));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.changeStatus(
                        ADMIN_ID, RELATIONSHIP_ID, SkillRelationshipStatus.ACTIVE
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(relationshipRepository, never()).saveAndFlush(any());
        verify(adminLogRepository, never()).save(any());
    }

    @Test
    void deleteShouldWriteAuditBeforeDeletingRelationship() {
        SkillRelationship relationship = relationship();
        when(relationshipRepository.findById(RELATIONSHIP_ID)).thenReturn(Optional.of(relationship));

        service.delete(ADMIN_ID, RELATIONSHIP_ID);

        InOrder order = inOrder(adminLogRepository, relationshipRepository);
        order.verify(adminLogRepository).save(any(AdminLog.class));
        order.verify(relationshipRepository).delete(relationship);
    }

    private SkillRelationship relationship() {
        SkillRelationship relationship = new SkillRelationship(
                required, candidate, "RELATED_TO",
                "Original approved rationale.", 10
        );
        ReflectionTestUtils.setField(relationship, "id", RELATIONSHIP_ID);
        return relationship;
    }

    private static Skill skill(Long id, String name, SkillStatus status) {
        Skill skill = new Skill(name, SkillType.HARD, null);
        ReflectionTestUtils.setField(skill, "id", id);
        skill.changeStatus(status);
        return skill;
    }
}
