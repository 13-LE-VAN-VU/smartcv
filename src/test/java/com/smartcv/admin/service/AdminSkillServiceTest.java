package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillSynonym;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminSkillServiceTest {

    private static final Long ADMIN_ID = 7L;
    private static final Long SKILL_ID = 11L;

    @Mock private SkillRepository skillRepository;
    @Mock private SkillSynonymRepository synonymRepository;
    @Mock private UserRepository userRepository;
    @Mock private AdminLogRepository adminLogRepository;

    private AdminSkillService service;
    private User admin;

    @BeforeEach
    void setUp() {
        service = new AdminSkillService(
                skillRepository,
                synonymRepository,
                userRepository,
                adminLogRepository,
                new ObjectMapper()
        );
        admin = mock(User.class);
        lenient().when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
    }

    @Test
    void createSkillShouldPersistSkillAndAuditLog() {
        when(skillRepository.findAll()).thenReturn(List.of());
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(skillRepository.saveAndFlush(any(Skill.class))).thenAnswer(invocation -> {
            Skill saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", SKILL_ID);
            return saved;
        });

        Skill result = service.createSkill(ADMIN_ID, "  Kotlin  ", SkillType.HARD, "Language");

        assertEquals("Kotlin", result.getName());
        assertEquals(SkillType.HARD, result.getType());
        assertEquals(SkillStatus.ACTIVE, result.getStatus());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void createSkillShouldRejectDuplicateNameIgnoringCaseAndWhitespace() {
        Skill existing = new Skill("Spring Boot", SkillType.HARD, null);
        when(skillRepository.findAll()).thenReturn(List.of(existing));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createSkill(ADMIN_ID, " spring   boot ", SkillType.HARD, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(skillRepository, never()).saveAndFlush(any());
        verify(adminLogRepository, never()).save(any());
    }

    @Test
    void createSkillShouldRejectNameAlreadyUsedBySynonym() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        SkillSynonym existing = new SkillSynonym(owner, "JVM Language");
        when(skillRepository.findAll()).thenReturn(List.of(owner));
        when(synonymRepository.findAll()).thenReturn(List.of(existing));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createSkill(ADMIN_ID, "jvm language", SkillType.HARD, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updateSkillShouldExcludeItsOwnNameFromDuplicateCheck() {
        Skill existing = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(existing));
        when(skillRepository.findAll()).thenReturn(List.of(existing));
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(skillRepository.saveAndFlush(existing)).thenReturn(existing);

        Skill result = service.updateSkill(ADMIN_ID, SKILL_ID, "Java SE", SkillType.HARD, "Updated");

        assertEquals("Java SE", result.getName());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void changeStatusShouldWriteOldAndNewSnapshots() {
        Skill existing = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(existing));
        when(skillRepository.saveAndFlush(existing)).thenReturn(existing);

        service.changeSkillStatus(ADMIN_ID, SKILL_ID, SkillStatus.INACTIVE);

        assertEquals(SkillStatus.INACTIVE, existing.getStatus());
        ArgumentCaptor<AdminLog> captor = ArgumentCaptor.forClass(AdminLog.class);
        verify(adminLogRepository).save(captor.capture());
        assertNotNull(captor.getValue().getOldValue());
        assertNotNull(captor.getValue().getNewValue());
    }

    @Test
    void createSynonymShouldPersistSynonymAndAuditLog() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(owner));
        when(skillRepository.findAll()).thenReturn(List.of(owner));
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(synonymRepository.saveAndFlush(any(SkillSynonym.class)))
                .thenAnswer(invocation -> {
                    SkillSynonym saved = invocation.getArgument(0);
                    ReflectionTestUtils.setField(saved, "id", 21L);
                    return saved;
                });

        SkillSynonym result = service.createSynonym(ADMIN_ID, SKILL_ID, "Java Platform");

        assertEquals("Java Platform", result.getSynonym());
        assertEquals("java platform", result.getNormalizedValue());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void createSynonymShouldNormalizeUnicodeCompatibilityCharacters() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(owner));
        when(skillRepository.findAll()).thenReturn(List.of(owner));
        when(synonymRepository.findAll()).thenReturn(List.of());
        when(synonymRepository.saveAndFlush(any(SkillSynonym.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SkillSynonym result = service.createSynonym(ADMIN_ID, SKILL_ID, "ＡＰＩ");

        assertEquals("ＡＰＩ", result.getSynonym());
        assertEquals("api", result.getNormalizedValue());
    }

    @Test
    void updateSynonymShouldAllowKeepingItsOwnNormalizedValue() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        SkillSynonym existing = new SkillSynonym(owner, "Java Platform");
        ReflectionTestUtils.setField(existing, "id", 21L);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(owner));
        when(synonymRepository.findById(21L)).thenReturn(Optional.of(existing));
        when(skillRepository.findAll()).thenReturn(List.of(owner));
        when(synonymRepository.findAll()).thenReturn(List.of(existing));
        when(synonymRepository.saveAndFlush(existing)).thenReturn(existing);

        SkillSynonym result = service.updateSynonym(
                ADMIN_ID, SKILL_ID, 21L, "  JAVA   PLATFORM  "
        );

        assertEquals("JAVA   PLATFORM", result.getSynonym());
        assertEquals("java platform", result.getNormalizedValue());
        verify(adminLogRepository).save(any(AdminLog.class));
    }

    @Test
    void createSynonymShouldRejectInactiveSkill() {
        Skill inactive = skill(SKILL_ID, "Java", SkillStatus.INACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(inactive));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createSynonym(ADMIN_ID, SKILL_ID, "Java Platform")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(synonymRepository, never()).saveAndFlush(any());
    }

    @Test
    void createSynonymShouldRejectNameEqualToAnotherSkill() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        Skill other = skill(12L, "JavaScript", SkillStatus.ACTIVE);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(owner));
        when(skillRepository.findAll()).thenReturn(List.of(owner, other));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createSynonym(ADMIN_ID, SKILL_ID, " JavaScript ")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updateSynonymShouldRejectSynonymBelongingToAnotherSkill() {
        Skill requestedSkill = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        Skill otherSkill = skill(12L, "Python", SkillStatus.ACTIVE);
        SkillSynonym synonym = new SkillSynonym(otherSkill, "Py");
        ReflectionTestUtils.setField(synonym, "id", 99L);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(requestedSkill));
        when(synonymRepository.findById(99L)).thenReturn(Optional.of(synonym));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateSynonym(ADMIN_ID, SKILL_ID, 99L, "Python language")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void deleteSynonymShouldWriteAuditBeforeDeleting() {
        Skill owner = skill(SKILL_ID, "Java", SkillStatus.ACTIVE);
        SkillSynonym synonym = new SkillSynonym(owner, "Java SE");
        ReflectionTestUtils.setField(synonym, "id", 99L);
        when(skillRepository.findById(SKILL_ID)).thenReturn(Optional.of(owner));
        when(synonymRepository.findById(99L)).thenReturn(Optional.of(synonym));

        service.deleteSynonym(ADMIN_ID, SKILL_ID, 99L);

        verify(adminLogRepository).save(any(AdminLog.class));
        verify(synonymRepository).delete(synonym);
    }

    private static Skill skill(Long id, String name, SkillStatus status) {
        Skill skill = new Skill(name, SkillType.HARD, null);
        ReflectionTestUtils.setField(skill, "id", id);
        skill.changeStatus(status);
        return skill;
    }
}
