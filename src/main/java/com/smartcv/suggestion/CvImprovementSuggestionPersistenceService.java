package com.smartcv.suggestion;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.suggestion.AnalysisSuggestion;
import com.smartcv.persistence.entity.suggestion.EvidenceSource;
import com.smartcv.persistence.entity.suggestion.SuggestionEvidence;
import com.smartcv.persistence.entity.suggestion.SuggestionPriority;
import com.smartcv.persistence.entity.suggestion.SuggestionSource;
import com.smartcv.persistence.entity.suggestion.SuggestionType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class CvImprovementSuggestionPersistenceService {

    private static final Set<SuggestionType> AI_ALLOWED_TYPES = Set.of(
            SuggestionType.CV_CONTENT,
            SuggestionType.CV_FORMAT,
            SuggestionType.ATS_IMPROVEMENT
    );

    private final AnalysisRepository analysisRepository;
    private final AnalysisSkillRepository analysisSkillRepository;
    private final AnalysisSuggestionRepository suggestionRepository;
    private final SuggestionEvidenceRepository evidenceRepository;

    public CvImprovementSuggestionPersistenceService(
            AnalysisRepository analysisRepository,
            AnalysisSkillRepository analysisSkillRepository,
            AnalysisSuggestionRepository suggestionRepository,
            SuggestionEvidenceRepository evidenceRepository
    ) {
        this.analysisRepository = Objects.requireNonNull(analysisRepository);
        this.analysisSkillRepository = Objects.requireNonNull(analysisSkillRepository);
        this.suggestionRepository = Objects.requireNonNull(suggestionRepository);
        this.evidenceRepository = Objects.requireNonNull(evidenceRepository);
    }

    /**
     * Lưu SKILL_GAP bằng Java trong transaction riêng.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int saveJavaSuggestions(
            Long analysisId,
            List<SuggestionCommand> commands
    ) {
        return saveSuggestions(
                analysisId,
                commands,
                SuggestionSource.JAVA
        );
    }

    /**
     * Lưu đề xuất AI trong transaction riêng.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int saveAiSuggestions(
            Long analysisId,
            List<SuggestionCommand> commands
    ) {
        return saveSuggestions(
                analysisId,
                commands,
                SuggestionSource.AI
        );
    }

    private int saveSuggestions(
            Long analysisId,
            List<SuggestionCommand> commands,
            SuggestionSource expectedSource
    ) {
        if (analysisId == null || analysisId <= 0) {
            throw new IllegalArgumentException(
                    "Analysis ID không hợp lệ"
            );
        }

        Objects.requireNonNull(
                commands,
                "Suggestion commands must not be null"
        );

        Analysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis có ID: " + analysisId
                ));

        List<AnalysisSkill> analysisSkills = analysisSkillRepository
                .findAllByAnalysis_IdOrderBySkillNameSnapshotAsc(analysisId);

        Map<Long, AnalysisSkill> skillsById = new HashMap<>();

        for (AnalysisSkill skill : analysisSkills) {
            if (skill.getId() != null) {
                skillsById.put(skill.getId(), skill);
            }
        }

        Set<String> existingKeys = new HashSet<>();

        for (AnalysisSuggestion existing : suggestionRepository
                .findAllByAnalysis_IdOrderByCreatedAtDescIdDesc(analysisId)) {

            existingKeys.add(buildDeduplicationKey(
                    existing.getAnalysisSkillId(),
                    existing.getSuggestionType(),
                    existing.getContent()
            ));
        }

        int savedCount = 0;

        for (SuggestionCommand command : commands) {

            validateCommand(command, expectedSource);

            AnalysisSkill relatedSkill = null;

            if (command.analysisSkillId() != null) {

                relatedSkill = skillsById.get(
                        command.analysisSkillId()
                );

                if (relatedSkill == null) {
                    continue;
                }

                if (expectedSource == SuggestionSource.JAVA
                        && relatedSkill.getMatchStatus()
                        != SkillMatchStatus.MISSING) {
                    continue;
                }

            } else if (expectedSource == SuggestionSource.JAVA) {

                throw new IllegalArgumentException(
                        "Java SKILL_GAP phải gắn với AnalysisSkill"
                );
            }

            String key = buildDeduplicationKey(
                    command.analysisSkillId(),
                    command.suggestionType(),
                    command.content()
            );

            if (!existingKeys.add(key)) {
                continue;
            }

            AnalysisSuggestion suggestion = suggestionRepository.save(
                    new AnalysisSuggestion(
                            analysis,
                            relatedSkill,
                            command.suggestionType(),
                            expectedSource,
                            command.content(),
                            command.priority()
                    )
            );

            evidenceRepository.save(
                    new SuggestionEvidence(
                            suggestion,
                            command.evidenceText(),
                            null,
                            command.evidenceSource()
                    )
            );

            savedCount++;
        }

        return savedCount;
    }

    private void validateCommand(
            SuggestionCommand command,
            SuggestionSource expectedSource
    ) {
        Objects.requireNonNull(
                command,
                "Suggestion command must not be null"
        );

        Objects.requireNonNull(
                command.suggestionType(),
                "Suggestion type must not be null"
        );

        Objects.requireNonNull(
                command.priority(),
                "Suggestion priority must not be null"
        );

        Objects.requireNonNull(
                command.evidenceSource(),
                "Evidence source must not be null"
        );

        if (command.content() == null || command.content().isBlank()) {
            throw new IllegalArgumentException(
                    "Suggestion content không được để trống"
            );
        }

        if (command.evidenceText() == null
                || command.evidenceText().isBlank()) {
            throw new IllegalArgumentException(
                    "Suggestion evidence không được để trống"
            );
        }

        if (expectedSource == SuggestionSource.JAVA
                && command.suggestionType() != SuggestionType.SKILL_GAP) {
            throw new IllegalArgumentException(
                    "Java chỉ được tạo SKILL_GAP"
            );
        }

        if (expectedSource == SuggestionSource.AI
                && !AI_ALLOWED_TYPES.contains(command.suggestionType())) {
            throw new IllegalArgumentException(
                    "AI không được tạo loại suggestion này"
            );
        }
    }

    private String buildDeduplicationKey(
            Long analysisSkillId,
            SuggestionType type,
            String content
    ) {
        String normalizedContent = content == null
                ? ""
                : content.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");

        return String.valueOf(analysisSkillId)
                + "|" + type
                + "|" + normalizedContent;
    }

    public record SuggestionCommand(
            Long analysisSkillId,
            SuggestionType suggestionType,
            SuggestionPriority priority,
            String content,
            EvidenceSource evidenceSource,
            String evidenceText
    ) {
    }
}
