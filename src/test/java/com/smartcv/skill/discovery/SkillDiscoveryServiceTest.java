package com.smartcv.skill.discovery;

import com.smartcv.persistence.entity.analysis.SkillDiscoverySource;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SkillDiscoveryServiceTest {

    @Mock
    private SkillDiscoveryPersistenceService persistenceService;

    private SkillDiscoveryService service;

    @BeforeEach
    void setUp() {
        service = new SkillDiscoveryService(persistenceService);
    }

    @Test
    void shouldPersistProposalWhenExactJdEvidenceExists() {
        when(persistenceService.persistOne(
                eq(7L), eq("Docker"), eq("docker"),
                eq(SuggestedSkillType.HARD), eq(SkillDiscoverySource.JD), eq("Docker is a containerization technology required by the JD.")
        )).thenReturn(SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED);

        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L,
                "CV has Java experience",
                "Required: Docker and Kubernetes",
                List.of(new SkillDiscoveryProposal(
                        " Docker ", SuggestedSkillType.HARD,
                        "Docker", null, "Docker is a containerization technology required by the JD."))
        );

        assertEquals(1, result.proposalsReceived());
        assertEquals(1, result.persisted());
        assertEquals(0, result.skippedInvalid());
        verify(persistenceService).persistOne(
                7L, "Docker", "docker",
                SuggestedSkillType.HARD, SkillDiscoverySource.JD,
                "Docker is a containerization technology required by the JD."
        );
    }

    @Test
    void shouldDeriveBothSourceOnlyWhenEvidenceExistsInBothSnapshots() {
        when(persistenceService.persistOne(
                eq(7L), eq("Docker"), eq("docker"),
                eq(SuggestedSkillType.HARD), eq(SkillDiscoverySource.BOTH), eq("Docker is used to package applications in containers.")
        )).thenReturn(SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED);

        service.persistProposals(
                7L,
                "Built images with Docker",
                "Docker is required",
                List.of(new SkillDiscoveryProposal(
                        "Docker", SuggestedSkillType.HARD,
                        "Docker is required", "with Docker",
                        "Docker is used to package applications in containers."))
        );

        verify(persistenceService).persistOne(
                7L, "Docker", "docker",
                SuggestedSkillType.HARD, SkillDiscoverySource.BOTH,
                "Docker is used to package applications in containers."
        );
    }

    @Test
    void shouldRejectAiEvidenceThatDoesNotExactlyExistInEitherSnapshot() {
        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L,
                "Experienced in Java",
                "Must know Spring Boot",
                List.of(new SkillDiscoveryProposal(
                        "Kubernetes", SuggestedSkillType.HARD,
                        "Kubernetes is mandatory", "Used Kubernetes"))
        );

        assertEquals(1, result.skippedInvalid());
        verify(persistenceService, never()).persistOne(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldRejectNullTypeBlankNameAndOverlongEvidence() {
        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L,
                "Evidence in CV",
                "Evidence in JD",
                List.of(
                        new SkillDiscoveryProposal(" ", SuggestedSkillType.HARD,
                                "Evidence in JD", null, "Reason"),
                        new SkillDiscoveryProposal("Skill", null,
                                "Evidence in JD", null, "Reason"),
                        new SkillDiscoveryProposal("Skill", SuggestedSkillType.SOFT,
                                "x".repeat(1001), null, "Reason")
                )
        );

        assertEquals(3, result.skippedInvalid());
        verify(persistenceService, never()).persistOne(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void shouldDeduplicateNamesAfterNormalization() {
        when(persistenceService.persistOne(
                eq(7L), eq("Spring Boot"), eq("spring boot"),
                eq(SuggestedSkillType.HARD), eq(SkillDiscoverySource.JD), eq("Spring Boot framework used for backend applications.")
        )).thenReturn(SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED);

        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L,
                "",
                "Spring Boot is required",
                List.of(
                        new SkillDiscoveryProposal("Spring Boot", SuggestedSkillType.HARD,
                                "Spring Boot", null, "Spring Boot framework used for backend applications."),
                        new SkillDiscoveryProposal(" spring   boot ", SuggestedSkillType.SOFT,
                                "Spring Boot", null, "Duplicate proposal.")
                )
        );

        assertEquals(1, result.persisted());
        assertEquals(1, result.skippedDuplicate());
    }

    @Test
    void shouldRetryOnceAfterUniqueConstraintRace() {
        when(persistenceService.persistOne(
                eq(7L), eq("Redis"), eq("redis"),
                eq(SuggestedSkillType.HARD), eq(SkillDiscoverySource.JD), eq("Redis is a data store named in the JD.")
        )).thenThrow(new DataIntegrityViolationException("duplicate"))
                .thenReturn(SkillDiscoveryPersistenceService.PersistOneResult.PERSISTED);

        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L, "", "Redis required",
                List.of(new SkillDiscoveryProposal(
                        "Redis", SuggestedSkillType.HARD, "Redis", null,
                        "Redis is a data store named in the JD."))
        );

        assertEquals(1, result.persisted());
        verify(persistenceService, org.mockito.Mockito.times(2)).persistOne(
                7L, "Redis", "redis", SuggestedSkillType.HARD,
                SkillDiscoverySource.JD, "Redis is a data store named in the JD."
        );
    }

    @Test
    void shouldRejectInvalidAnalysisId() {
        assertThrows(IllegalArgumentException.class, () ->
                service.persistProposals(0L, "CV", "JD", List.of()));
    }


    @Test
    void shouldRejectProposalWithoutAiExplanation() {
        SkillDiscoveryPersistenceResult result = service.persistProposals(
                7L, "", "Docker is required",
                List.of(new SkillDiscoveryProposal(
                        "Docker", SuggestedSkillType.HARD,
                        "Docker is required", null, "  "))
        );
        assertEquals(1, result.skippedInvalid());
        verify(persistenceService, never()).persistOne(
                any(), any(), any(), any(), any(), any());
    }
}
