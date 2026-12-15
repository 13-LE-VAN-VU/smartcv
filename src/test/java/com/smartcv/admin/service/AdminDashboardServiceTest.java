package com.smartcv.admin.service;

import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.audit.AdminReviewActivityProjection;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceTest {

    @Mock SkillRepository skillRepository;
    @Mock DiscoveredSkillRepository discoveredSkillRepository;
    @Mock AnalysisSkillDiscoveryRunRepository discoveryRunRepository;
    @Mock AdminLogRepository adminLogRepository;

    private AdminDashboardService service;

    @BeforeEach
    void setUp() {
        service = new AdminDashboardService(
                skillRepository, discoveredSkillRepository,
                discoveryRunRepository, adminLogRepository);
    }

    @Test
    void summaryShouldAggregateSkillDictionaryAndSuggestionStatuses() {
        when(skillRepository.count()).thenReturn(20L);
        when(skillRepository.countByType(SkillType.HARD)).thenReturn(14L);
        when(skillRepository.countByType(SkillType.SOFT)).thenReturn(6L);
        when(skillRepository.countByStatus(SkillStatus.ACTIVE)).thenReturn(18L);
        when(skillRepository.countByStatus(SkillStatus.INACTIVE)).thenReturn(2L);
        when(discoveredSkillRepository.count()).thenReturn(9L);
        when(discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.PENDING)).thenReturn(3L);
        when(discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.APPROVED)).thenReturn(2L);
        when(discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.REJECTED)).thenReturn(1L);
        when(discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.MERGED)).thenReturn(3L);

        var result = service.getSummary();

        assertEquals(20L, result.totalSkills());
        assertEquals(14L, result.hardSkills());
        assertEquals(6L, result.softSkills());
        assertEquals(18L, result.activeSkills());
        assertEquals(2L, result.inactiveSkills());
        assertEquals(9L, result.totalDiscoveredSkills());
        assertEquals(3L, result.pendingSuggestions());
        assertEquals(2L, result.approvedSuggestions());
        assertEquals(1L, result.rejectedSuggestions());
        assertEquals(3L, result.mergedSuggestions());
    }

    @Test
    void discoveryRunStatisticsShouldCountAllRunStatuses() {
        when(discoveryRunRepository.count()).thenReturn(12L);
        when(discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.PENDING)).thenReturn(2L);
        when(discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.COMPLETED)).thenReturn(7L);
        when(discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.FAILED)).thenReturn(2L);
        when(discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.SKIPPED)).thenReturn(1L);

        var result = service.getDiscoveryRunStatistics();

        assertEquals(12L, result.totalRuns());
        assertEquals(2L, result.pending());
        assertEquals(7L, result.completed());
        assertEquals(2L, result.failed());
        assertEquals(1L, result.skipped());
    }

    @Test
    void activityShouldFillDaysWithoutActionsWithZeroCounts() {
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 3);
        AdminReviewActivityProjection row = projection(
                Date.valueOf(LocalDate.of(2026, 12, 2)),
                "APPROVE_DISCOVERED_SKILL", 2L);
        when(adminLogRepository.countDiscoveredSkillReviewActionsByDay(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(row));

        var result = service.getReviewActivity(from, to);

        assertEquals(3, result.activities().size());
        assertEquals(0L, result.activities().get(0).total());
        assertEquals(2L, result.activities().get(1).approveCount());
        assertEquals(2L, result.activities().get(1).total());
        assertEquals(0L, result.activities().get(2).total());
    }

    @Test
    void activityShouldRejectRangeLongerThan366Days() {
        LocalDate from = LocalDate.of(2025, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 2);
        assertThrows(IllegalArgumentException.class,
                () -> service.getReviewActivity(from, to));
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void activityShouldRejectFromAfterTo() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getReviewActivity(
                        LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1)));
        verifyNoInteractions(adminLogRepository);
    }

    private static AdminReviewActivityProjection projection(
            Date date, String action, Long total
    ) {
        return new AdminReviewActivityProjection() {
            public Date getActivityDate() { return date; }
            public String getActionType() { return action; }
            public Long getTotal() { return total; }
        };
    }
}
