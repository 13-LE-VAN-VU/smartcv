package com.smartcv.skill.discovery;

import com.smartcv.persistence.entity.analysis.SkillDiscoverySource;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Kiểm tra đề xuất AI bằng Java rồi chuyển sang tầng persistence.
 * Không lưu CV/JD/evidence vào database.
 */
@Service
public class SkillDiscoveryService {

    private static final int MAX_SKILL_NAME_LENGTH = 255;
    private static final int MAX_EVIDENCE_LENGTH = 1000;

    private final SkillDiscoveryPersistenceService persistenceService;

    public SkillDiscoveryService(
            SkillDiscoveryPersistenceService persistenceService
    ) {
        this.persistenceService = Objects.requireNonNull(persistenceService);
    }

    public SkillDiscoveryPersistenceResult persistProposals(
            Long analysisId,
            String cvText,
            String jdText,
            List<SkillDiscoveryProposal> proposals
    ) {
        validateAnalysisId(analysisId);
        if (cvText == null || jdText == null) {
            throw new IllegalArgumentException("CV/JD snapshot không được null");
        }

        List<SkillDiscoveryProposal> safeProposals =
                proposals == null ? List.of() : proposals;

        int persisted = 0;
        int skippedInvalid = 0;
        int skippedCatalog = 0;
        int skippedDuplicate = 0;
        Set<String> processedNames = new HashSet<>();

        for (SkillDiscoveryProposal proposal : safeProposals) {
            ValidatedProposal validated = validateProposal(
                    proposal, cvText, jdText);

            if (validated == null) {
                skippedInvalid++;
                continue;
            }

            if (!processedNames.add(validated.normalizedName())) {
                skippedDuplicate++;
                continue;
            }

            SkillDiscoveryPersistenceService.PersistOneResult result;
            try {
                result = persistenceService.persistOne(
                        analysisId,
                        validated.skillName(),
                        validated.normalizedName(),
                        validated.suggestedType(),
                        validated.source(),
                        validated.aiExplanation()
                );
            } catch (DataIntegrityViolationException raceCondition) {
                // Unique key là hàng rào cuối cùng. Đọc lại trong transaction mới:
                // nếu request khác vừa tạo cùng normalized name, lần gọi này sẽ
                // tăng occurrence_count hoặc nhận diện bản ghi Analysis đã có.
                result = persistenceService.persistOne(
                        analysisId,
                        validated.skillName(),
                        validated.normalizedName(),
                        validated.suggestedType(),
                        validated.source(),
                        validated.aiExplanation()
                );
            }

            switch (result) {
                case PERSISTED -> persisted++;
                case CATALOG_MATCH -> skippedCatalog++;
                case ALREADY_RECORDED, ALREADY_RESOLVED -> skippedDuplicate++;
            }
        }

        return new SkillDiscoveryPersistenceResult(
                safeProposals.size(), persisted, skippedInvalid,
                skippedCatalog, skippedDuplicate
        );
    }

    private ValidatedProposal validateProposal(
            SkillDiscoveryProposal proposal,
            String cvText,
            String jdText
    ) {
        if (proposal == null
                || proposal.skillName() == null
                || proposal.suggestedType() == null) {
            return null;
        }

        String skillName = proposal.skillName().trim();
        if (skillName.isBlank() || skillName.length() > MAX_SKILL_NAME_LENGTH) {
            return null;
        }

        String normalizedName = SkillNameNormalizer.normalize(skillName);
        if (normalizedName == null || normalizedName.length() > MAX_SKILL_NAME_LENGTH) {
            return null;
        }

        boolean inJd = isExactEvidence(proposal.jdEvidence(), jdText);
        boolean inCv = isExactEvidence(proposal.cvEvidence(), cvText);
        if (!inJd && !inCv) {
            return null;
        }

        SkillDiscoverySource source = inJd && inCv
                ? SkillDiscoverySource.BOTH
                : inJd ? SkillDiscoverySource.JD : SkillDiscoverySource.CV;

        String aiExplanation = normalizeExplanation(proposal.aiExplanation());
        if (aiExplanation == null) {
            return null;
        }

        return new ValidatedProposal(
                skillName, normalizedName, proposal.suggestedType(), source,
                aiExplanation);
    }

    private boolean isExactEvidence(String evidence, String sourceText) {
        return evidence != null
                && !evidence.isBlank()
                && evidence.length() <= MAX_EVIDENCE_LENGTH
                && sourceText.contains(evidence);
    }

    private String normalizeExplanation(String explanation) {
        if (explanation == null || explanation.isBlank()) {
            return null;
        }
        String normalized = explanation.trim().replaceAll("\\s+", " ");
        if (normalized.length() > 1000) {
            return null;
        }
        return normalized;
    }

    private void validateAnalysisId(Long analysisId) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException("Analysis ID phải lớn hơn 0");
        }
    }

    private record ValidatedProposal(
            String skillName,
            String normalizedName,
            SuggestedSkillType suggestedType,
            SkillDiscoverySource source,
            String aiExplanation
    ) {
    }
}
