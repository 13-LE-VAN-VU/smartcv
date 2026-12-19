package com.smartcv.analysis.service;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.cv.Cv;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AnalysisHistoryServiceTest {

    private AnalysisRepository analysisRepository;
    private JdSnapshotRepository jdSnapshotRepository;
    private AnalysisHistoryService service;

    @BeforeEach
    void setUp() {
        analysisRepository = mock(AnalysisRepository.class);
        jdSnapshotRepository = mock(JdSnapshotRepository.class);
        service = new AnalysisHistoryService(
                analysisRepository,
                jdSnapshotRepository
        );
    }

    @Test
    void shouldReturnOnlyCurrentUsersPagedHistory() {
        Long userId = 42L;
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 19, 10, 0);

        Cv cv = mock(Cv.class);
        when(cv.getFileName()).thenReturn("backend-developer.pdf");

        Analysis analysis = mock(Analysis.class);
        when(analysis.getId()).thenReturn(15L);
        when(analysis.getCv()).thenReturn(cv);
        when(analysis.getStatus()).thenReturn(AnalysisStatus.COMPLETED);
        when(analysis.getTotalScore()).thenReturn(new BigDecimal("82.50"));
        when(analysis.getCreatedAt()).thenReturn(createdAt);
        when(analysis.getCompletedAt()).thenReturn(createdAt.plusMinutes(2));

        JdSnapshot snapshot = mock(JdSnapshot.class);
        when(snapshot.getAnalysis()).thenReturn(analysis);
        when(snapshot.getJobTitle()).thenReturn("Java Backend Developer");

        when(analysisRepository.findAllByUser_IdOrderByCreatedAtDescIdDesc(
                eq(userId), any(Pageable.class)
        )).thenReturn(new PageImpl<>(
                List.of(analysis),
                PageRequest.of(0, 10),
                1
        ));
        when(jdSnapshotRepository.findAllByAnalysis_IdIn(List.of(15L)))
                .thenReturn(List.of(snapshot));

        var response = service.getHistory(userId, 0, 10);

        assertEquals(1, response.items().size());
        assertEquals(15L, response.items().getFirst().analysisId());
        assertEquals("COMPLETED", response.items().getFirst().status());
        assertEquals(new BigDecimal("82.50"), response.items().getFirst().totalScore());
        assertEquals("backend-developer.pdf", response.items().getFirst().cvFileName());
        assertEquals("Java Backend Developer", response.items().getFirst().jobTitle());
        assertEquals(1, response.totalElements());
        assertTrue(response.first());
        assertTrue(response.last());

        verify(analysisRepository).findAllByUser_IdOrderByCreatedAtDescIdDesc(
                eq(userId), any(Pageable.class)
        );
    }

    @Test
    void shouldNotQuerySnapshotsWhenHistoryIsEmpty() {
        when(analysisRepository.findAllByUser_IdOrderByCreatedAtDescIdDesc(
                eq(42L), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        var response = service.getHistory(42L, 0, 10);

        assertTrue(response.items().isEmpty());
        assertEquals(0, response.totalElements());
        verifyNoInteractions(jdSnapshotRepository);
    }

    @Test
    void shouldRejectInvalidPageAndSize() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.getHistory(42L, -1, 10)
        );
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.getHistory(42L, 0, 51)
        );
        verifyNoInteractions(analysisRepository, jdSnapshotRepository);
    }
}
