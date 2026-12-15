package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.admin.dto.ApproveDiscoveredSkillRequest;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.skill.*;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.analysis.AnalysisUnrecognizedSkillRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDiscoveredSkillServiceTest {

    @Mock DiscoveredSkillRepository discoveredRepository;
    @Mock AnalysisUnrecognizedSkillRepository occurrenceRepository;
    @Mock SkillRepository skillRepository;
    @Mock SkillSynonymRepository synonymRepository;
    @Mock UserRepository userRepository;
    @Mock AdminLogRepository adminLogRepository;

    private AdminDiscoveredSkillService service;

    @BeforeEach
    void setUp() {
        service = new AdminDiscoveredSkillService(
                discoveredRepository, occurrenceRepository, skillRepository,
                synonymRepository, userRepository, adminLogRepository,
                new ObjectMapper());
    }

    private DiscoveredSkill pending(String name) {
        DiscoveredSkill skill = new DiscoveredSkill(
                name, name.toLowerCase(), SuggestedSkillType.HARD, LocalDateTime.now());
        ReflectionTestUtils.setField(skill, "id", 10L);
        return skill;
    }

    private Skill activeSkill(Long id, String name) {
        Skill skill = new Skill(name, SkillType.HARD, null);
        ReflectionTestUtils.setField(skill, "id", id);
        return skill;
    }

    @Test
    void approveShouldCreateCatalogSkillAndWriteAuditLog() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(mock(User.class)));
        DiscoveredSkill discovered = pending("Kubernetes");
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));
        when(skillRepository.findAll()).thenReturn(List.of());
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(skillRepository.saveAndFlush(any(Skill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(discoveredRepository.saveAndFlush(any(DiscoveredSkill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.approve(1L, 10L,
                new ApproveDiscoveredSkillRequest(SkillType.HARD,
                        "Container orchestration platform", "Verified"));

        assertEquals(DiscoveredSkillStatus.APPROVED, response.status());
        assertEquals(DiscoveredSkillStatus.APPROVED, discovered.getStatus());
        assertNotNull(discovered.getResolvedSkill());
        verify(skillRepository).saveAndFlush(any(Skill.class));
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void approveShouldRejectDuplicateCatalogName() {
        DiscoveredSkill discovered = pending("Docker");
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));
        when(skillRepository.findAll()).thenReturn(List.of(activeSkill(3L, "docker")));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.approve(1L, 10L,
                        new ApproveDiscoveredSkillRequest(SkillType.HARD, null, null)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(skillRepository, never()).saveAndFlush(any(Skill.class));
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void rejectShouldChangeStatusAndWriteAuditLog() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(mock(User.class)));
        DiscoveredSkill discovered = pending("Terraform");
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));
        when(discoveredRepository.saveAndFlush(any(DiscoveredSkill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.reject(1L, 10L, "Not a distinct skill");

        assertEquals(DiscoveredSkillStatus.REJECTED, response.status());
        assertEquals("Not a distinct skill", response.reviewNote());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void mergeShouldCreateSynonymAndLinkExistingSkill() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(mock(User.class)));
        DiscoveredSkill discovered = pending("K8s");
        Skill target = activeSkill(5L, "Kubernetes");
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));
        when(skillRepository.findById(5L)).thenReturn(Optional.of(target));
        when(skillRepository.findAll()).thenReturn(List.of(target));
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(synonymRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(discoveredRepository.saveAndFlush(any(DiscoveredSkill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.merge(1L, 10L, 5L, "Equivalent abbreviation");

        assertEquals(DiscoveredSkillStatus.MERGED, response.status());
        assertEquals(5L, response.resolvedSkillId());
        verify(synonymRepository).saveAndFlush(any());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void mergeShouldRejectInactiveTarget() {
        DiscoveredSkill discovered = pending("K8s");
        Skill target = new Skill("Kubernetes", SkillType.HARD, null);
        target.changeStatus(SkillStatus.INACTIVE);
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));
        when(skillRepository.findById(5L)).thenReturn(Optional.of(target));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.merge(1L, 10L, 5L, null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void moderationShouldRejectAlreadyReviewedProposal() {
        DiscoveredSkill discovered = pending("Terraform");
        discovered.reject("Already reviewed");
        when(discoveredRepository.findByIdWithLock(10L)).thenReturn(Optional.of(discovered));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.reject(1L, 10L, "Second review"));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(adminLogRepository);
    }
}
