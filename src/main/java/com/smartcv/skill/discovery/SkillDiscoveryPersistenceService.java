package com.smartcv.skill.discovery;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkillDiscoveryRun;
import com.smartcv.persistence.entity.analysis.AnalysisUnrecognizedSkill;
import com.smartcv.persistence.entity.analysis.AnalysisStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.entity.analysis.SkillDiscoverySource;
import com.smartcv.persistence.entity.skill.DiscoveredSkill;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillSynonym;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;
import com.smartcv.persistence.repository.analysis.AnalysisUnrecognizedSkillRepository;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Các thao tác ghi Skill Discovery.
 *
 * - Mỗi proposal được lưu trong transaction riêng.
 * - Mỗi Analysis chỉ có tối đa một Discovery Run.
 * - Chỉ Analysis COMPLETED/PARTIAL mới được chạy Discovery.
 * - Analysis FAILED sẽ có Run SKIPPED.
 * - Khóa Analysis trước khi khóa Discovery Run để tuần tự hóa
 *   các thao tác tạo và cập nhật Run.
 */
@Service
public class SkillDiscoveryPersistenceService {

    private final AnalysisRepository analysisRepository;
    private final AnalysisSkillDiscoveryRunRepository runRepository;
    private final AnalysisUnrecognizedSkillRepository unrecognizedRepository;
    private final DiscoveredSkillRepository discoveredSkillRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository skillSynonymRepository;

    public SkillDiscoveryPersistenceService(
            AnalysisRepository analysisRepository,
            AnalysisSkillDiscoveryRunRepository runRepository,
            AnalysisUnrecognizedSkillRepository unrecognizedRepository,
            DiscoveredSkillRepository discoveredSkillRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository skillSynonymRepository
    ) {
        this.analysisRepository = analysisRepository;
        this.runRepository = runRepository;
        this.unrecognizedRepository = unrecognizedRepository;
        this.discoveredSkillRepository = discoveredSkillRepository;
        this.skillRepository = skillRepository;
        this.skillSynonymRepository = skillSynonymRepository;
    }

    // =========================================================
    // 1. PERSIST DISCOVERED SKILL
    // =========================================================

    /**
     * Lưu một proposal trong transaction riêng.
     */
    /** Tương thích với các caller cũ; bản ghi cũ không có giải thích AI. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PersistOneResult persistOne(
            Long analysisId,
            String skillName,
            String normalizedName,
            SuggestedSkillType suggestedType,
            SkillDiscoverySource source
    ) {
        return persistOne(analysisId, skillName, normalizedName,
                suggestedType, source, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PersistOneResult persistOne(
            Long analysisId,
            String skillName,
            String normalizedName,
            SuggestedSkillType suggestedType,
            SkillDiscoverySource source,
            String aiExplanation
    ) {
        Analysis analysis = findAnalysis(analysisId);

        if (!isEligible(analysis)) {
            throw new IllegalStateException(
                    "Analysis không đủ điều kiện lưu Discovery: "
                            + analysis.getStatus()
            );
        }

        // Một Analysis chỉ được ghi nhận một lần cho mỗi normalized name.
        if (unrecognizedRepository
                .existsByAnalysis_IdAndNormalizedNameSnapshot(
                        analysisId,
                        normalizedName
                )) {
            return PersistOneResult.ALREADY_RECORDED;
        }

        if (existsInCatalog(normalizedName)) {
            return PersistOneResult.CATALOG_MATCH;
        }

        LocalDateTime now = LocalDateTime.now();

        DiscoveredSkill discoveredSkill = discoveredSkillRepository
                .findByNormalizedNameWithLock(normalizedName)
                .orElse(null);

        if (discoveredSkill == null) {
            discoveredSkill = new DiscoveredSkill(
                    skillName,
                    normalizedName,
                    suggestedType,
                    now
            );

            discoveredSkill =
                    discoveredSkillRepository.saveAndFlush(discoveredSkill);

        } else {

            if (discoveredSkill.getStatus() == DiscoveredSkillStatus.APPROVED
                    || discoveredSkill.getStatus()
                    == DiscoveredSkillStatus.MERGED) {

                return PersistOneResult.ALREADY_RESOLVED;
            }

            discoveredSkill.recordOccurrence(now);

            discoveredSkill =
                    discoveredSkillRepository.saveAndFlush(discoveredSkill);
        }

        AnalysisUnrecognizedSkill record =
                new AnalysisUnrecognizedSkill(
                        analysis,
                        discoveredSkill,
                        skillName,
                        normalizedName,
                        suggestedType,
                        source,
                        aiExplanation
                );

        unrecognizedRepository.saveAndFlush(record);

        return PersistOneResult.PERSISTED;
    }

    // =========================================================
    // 2. PREPARE RUN
    // =========================================================

    /**
     * Chuẩn bị Discovery Run sau khi Analysis Finalization.
     *
     * Phương thức này không thực hiện AI Discovery.
     * Nó chỉ bảo đảm Run tồn tại và xác định có được dispatch hay không.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PrepareRunResult prepareRun(Long analysisId) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        Optional<AnalysisSkillDiscoveryRun> optionalRun =
                runRepository.findByAnalysisIdWithLock(analysisId);

        // Analysis FAILED: không chạy Discovery.
        if (analysis.getStatus() == AnalysisStatus.FAILED) {

            AnalysisSkillDiscoveryRun run = optionalRun.orElseGet(
                    () -> new AnalysisSkillDiscoveryRun(analysis)
            );

            if (run.getStatus() == SkillDiscoveryRunStatus.PENDING) {
                run.skip(LocalDateTime.now());
                runRepository.saveAndFlush(run);
            }

            return PrepareRunResult.SKIPPED;
        }

        // Chỉ COMPLETED/PARTIAL mới đủ điều kiện.
        if (!isEligible(analysis)) {
            return PrepareRunResult.NOT_ELIGIBLE;
        }

        // Chưa có Run: tạo Run mới.
        if (optionalRun.isEmpty()) {

            AnalysisSkillDiscoveryRun run =
                    new AnalysisSkillDiscoveryRun(analysis);

            runRepository.saveAndFlush(run);

            return PrepareRunResult.READY_TO_DISPATCH;
        }

        AnalysisSkillDiscoveryRun run = optionalRun.get();

        if (run.getStatus() != SkillDiscoveryRunStatus.PENDING) {
            return PrepareRunResult.TERMINAL;
        }

        // Run đã được worker bắt đầu, không dispatch lần nữa.
        if (run.getStartedAt() != null) {
            return PrepareRunResult.ALREADY_STARTED;
        }

        return PrepareRunResult.READY_TO_DISPATCH;
    }

    // =========================================================
    // 3. START RUN
    // =========================================================

    /**
     * Worker gọi phương thức này trước khi thực hiện Discovery.
     *
     * @return true nếu worker nhận được quyền xử lý;
     *         false nếu Run không còn đủ điều kiện xử lý.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean startRun(
            Long analysisId,
            String provider,
            String model
    ) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        // Nếu Analysis FAILED, chuyển Run sang SKIPPED.
        if (analysis.getStatus() == AnalysisStatus.FAILED) {
            skipPendingRun(analysis);
            return false;
        }

        if (!isEligible(analysis)) {
            return false;
        }

        AnalysisSkillDiscoveryRun run = runRepository
                .findByAnalysisIdWithLock(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Chưa chuẩn bị Discovery Run cho Analysis ID: "
                                + analysisId
                ));

        // Chỉ cho phép một worker bắt đầu Run.
        if (run.getStatus() != SkillDiscoveryRunStatus.PENDING
                || run.getStartedAt() != null) {
            return false;
        }

        run.start(provider, model, LocalDateTime.now());

        runRepository.saveAndFlush(run);

        return true;
    }

    // =========================================================
    // 4. RECOVER RUN
    // =========================================================

    /**
     * Khôi phục Discovery Run khi ứng dụng khởi động.
     *
     * Xử lý:
     * - Analysis FAILED: tạo hoặc chuyển Run thành SKIPPED.
     * - Analysis COMPLETED/PARTIAL chưa có Run: tạo Run mới.
     * - PENDING đã bắt đầu: reset trạng thái bắt đầu để dispatch lại.
     * - PENDING chưa bắt đầu: sẵn sàng dispatch.
     * - Run terminal: không xử lý lại.
     *
     * @return true nếu Run cần được dispatch;
     *         false nếu không cần dispatch.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean recoverRun(Long analysisId) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        Optional<AnalysisSkillDiscoveryRun> optionalRun =
                runRepository.findByAnalysisIdWithLock(analysisId);

        // Analysis FAILED: bỏ qua Discovery.
        if (analysis.getStatus() == AnalysisStatus.FAILED) {

            AnalysisSkillDiscoveryRun run = optionalRun.orElseGet(
                    () -> new AnalysisSkillDiscoveryRun(analysis)
            );

            if (run.getStatus() == SkillDiscoveryRunStatus.PENDING) {
                run.skip(LocalDateTime.now());
                runRepository.saveAndFlush(run);
            }

            return false;
        }

        if (!isEligible(analysis)) {
            return false;
        }

        // Analysis đã hoàn tất nhưng chưa có Discovery Run.
        if (optionalRun.isEmpty()) {

            AnalysisSkillDiscoveryRun run =
                    new AnalysisSkillDiscoveryRun(analysis);

            runRepository.saveAndFlush(run);

            return true;
        }

        AnalysisSkillDiscoveryRun run = optionalRun.get();

        // Không khôi phục Run đã kết thúc.
        if (run.getStatus() != SkillDiscoveryRunStatus.PENDING) {
            return false;
        }

        // Run bị gián đoạn khi JVM dừng.
        if (run.getStartedAt() != null) {
            run.recoverAfterRestart();
            runRepository.saveAndFlush(run);
        }

        return true;
    }

    // =========================================================
    // 5. COMPLETE RUN
    // =========================================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeRun(Long analysisId) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        if (!isEligible(analysis)) {
            throw new IllegalStateException(
                    "Analysis không còn đủ điều kiện hoàn tất Discovery"
            );
        }

        AnalysisSkillDiscoveryRun run = findRunWithLock(analysisId);

        run.complete(LocalDateTime.now());

        runRepository.saveAndFlush(run);
    }

    // =========================================================
    // 6. FAIL RUN
    // =========================================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failRun(Long analysisId, String errorCode) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        if (!isEligible(analysis)) {
            throw new IllegalStateException(
                    "Analysis không còn đủ điều kiện kết thúc Discovery"
            );
        }

        AnalysisSkillDiscoveryRun run = findRunWithLock(analysisId);

        run.fail(errorCode, LocalDateTime.now());

        runRepository.saveAndFlush(run);
    }

    // =========================================================
    // 7. SKIP RUN
    // =========================================================

    /**
     * Chỉ cho phép SKIP khi Analysis FAILED.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void skipRun(Long analysisId) {

        Analysis analysis = findAnalysisWithLock(analysisId);

        if (analysis.getStatus() != AnalysisStatus.FAILED) {
            throw new IllegalStateException(
                    "Chỉ Analysis FAILED mới được SKIP Skill Discovery"
            );
        }

        skipPendingRun(analysis);
    }

    /**
     * Tạo Run nếu chưa có và chuyển PENDING thành SKIPPED.
     */
    private void skipPendingRun(Analysis analysis) {

        AnalysisSkillDiscoveryRun run = runRepository
                .findByAnalysisIdWithLock(analysis.getId())
                .orElseGet(
                        () -> new AnalysisSkillDiscoveryRun(analysis)
                );

        if (run.getStatus() == SkillDiscoveryRunStatus.PENDING) {
            run.skip(LocalDateTime.now());
            runRepository.saveAndFlush(run);
        }
    }

    // =========================================================
    // 8. CATALOG VALIDATION
    // =========================================================

    private boolean existsInCatalog(String normalizedName) {

        for (Skill skill : skillRepository.findAll()) {
            if (normalizedName.equals(
                    SkillNameNormalizer.normalize(skill.getName())
            )) {
                return true;
            }
        }

        for (SkillSynonym synonym : skillSynonymRepository.findAll()) {
            if (normalizedName.equals(
                    SkillNameNormalizer.normalize(synonym.getSynonym())
            )) {
                return true;
            }
        }

        return false;
    }

    // =========================================================
    // 9. HELPER METHODS
    // =========================================================

    private boolean isEligible(Analysis analysis) {
        return analysis.getStatus() == AnalysisStatus.COMPLETED
                || analysis.getStatus() == AnalysisStatus.PARTIAL;
    }

    private Analysis findAnalysis(Long analysisId) {
        return analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis ID: " + analysisId
                ));
    }

    private Analysis findAnalysisWithLock(Long analysisId) {
        return analysisRepository.findByIdWithLock(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Analysis ID: " + analysisId
                ));
    }

    private AnalysisSkillDiscoveryRun findRunWithLock(Long analysisId) {
        return runRepository.findByAnalysisIdWithLock(analysisId)
                .orElseThrow(() -> new IllegalStateException(
                        "Không tìm thấy Discovery Run cho Analysis ID: "
                                + analysisId
                ));
    }

    // =========================================================
    // 10. RESULT ENUMS
    // =========================================================

    public enum PrepareRunResult {
        READY_TO_DISPATCH,
        ALREADY_STARTED,
        TERMINAL,
        SKIPPED,
        NOT_ELIGIBLE
    }

    public enum PersistOneResult {
        PERSISTED,
        CATALOG_MATCH,
        ALREADY_RECORDED,
        ALREADY_RESOLVED
    }
}
