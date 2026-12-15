package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminReviewHistoryServiceTest {

    @Mock AdminLogRepository adminLogRepository;
    private AdminReviewHistoryService service;

    @BeforeEach
    void setUp() {
        service = new AdminReviewHistoryService(adminLogRepository, new ObjectMapper());
    }

    @Test
    void searchShouldRestrictResultsToReviewActionsAndMapSnapshot() {
        User actor = new User("Admin User", "admin01", "admin@example.com", "hash");
        AdminLog log = new AdminLog(actor, "APPROVE_DISCOVERED_SKILL",
                AdminLogTargetType.DISCOVERED_SKILL, 22L, "Docker",
                "{\"status\":\"PENDING\"}",
                "{\"status\":\"APPROVED\",\"resolvedSkillId\":9,\"reviewNote\":\"Verified\"}",
                AdminLogResult.SUCCESS, "Duyệt kỹ năng AI");
        ReflectionTestUtils.setField(log, "id", 100L);
        ReflectionTestUtils.setField(log, "createdAt", LocalDateTime.of(2026, 12, 12, 10, 0));
        when(adminLogRepository.searchDiscoveredSkillReviewHistory(
                eq(AdminLogTargetType.DISCOVERED_SKILL), anyList(),
                eq("APPROVE_DISCOVERED_SKILL"), eq("admin"), eq("Docker"),
                eq(LocalDate.of(2026, 12, 1).atStartOfDay()),
                eq(LocalDate.of(2026, 12, 12).plusDays(1).atStartOfDay()),
                eq(AdminLogResult.SUCCESS), any()))
                .thenReturn(new PageImpl<>(List.of(log)));

        var page = service.search("APPROVE_DISCOVERED_SKILL", " admin ", " Docker ",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12),
                AdminLogResult.SUCCESS, PageRequest.of(0, 20));

        assertEquals(1, page.getTotalElements());
        var item = page.getContent().get(0);
        assertEquals(100L, item.id());
        assertEquals("admin01", item.actorUsername());
        assertEquals("Admin User", item.actorFullName());
        assertEquals(22L, item.discoveredSkillId());
        assertEquals("Docker", item.skillName());
        assertEquals("APPROVED", item.resultingStatus());
        assertEquals(9L, item.resolvedSkillId());
        assertEquals("Verified", item.reviewNote());
    }

    @Test
    void searchShouldRejectActionOutsideAiSuggestionReview() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.search("CREATE", null, null, null, null, null,
                        PageRequest.of(0, 20)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void searchShouldRejectInvalidDateRange() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.search(null, null, null,
                        LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 1),
                        null, PageRequest.of(0, 20)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(adminLogRepository);
    }
}
