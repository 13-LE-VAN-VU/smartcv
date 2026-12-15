package com.smartcv.admin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.admin.dto.*;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.entity.skill.*;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.analysis.AnalysisUnrecognizedSkillRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import com.smartcv.skill.discovery.SkillNameNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminDiscoveredSkillService {

    private final DiscoveredSkillRepository discoveredRepository;
    private final AnalysisUnrecognizedSkillRepository occurrenceRepository;
    private final SkillRepository skillRepository;
    private final SkillSynonymRepository synonymRepository;
    private final UserRepository userRepository;
    private final AdminLogRepository adminLogRepository;
    private final ObjectMapper objectMapper;

    public AdminDiscoveredSkillService(
            DiscoveredSkillRepository discoveredRepository,
            AnalysisUnrecognizedSkillRepository occurrenceRepository,
            SkillRepository skillRepository,
            SkillSynonymRepository synonymRepository,
            UserRepository userRepository,
            AdminLogRepository adminLogRepository,
            ObjectMapper objectMapper
    ) {
        this.discoveredRepository = discoveredRepository;
        this.occurrenceRepository = occurrenceRepository;
        this.skillRepository = skillRepository;
        this.synonymRepository = synonymRepository;
        this.userRepository = userRepository;
        this.adminLogRepository = adminLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<DiscoveredSkillResponse> search(
            String keyword, DiscoveredSkillStatus status,
            SuggestedSkillType type, Pageable pageable
    ) {
        String q = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return discoveredRepository.search(q, status, type, pageable)
                .map(DiscoveredSkillResponse::from);
    }

    @Transactional(readOnly = true)
    public DiscoveredSkillDetailResponse getDetail(Long id) {
        DiscoveredSkill skill = findWithResolvedSkill(id);
        List<DiscoveredSkillOccurrenceResponse> occurrences = occurrenceRepository
                .findAllByDiscoveredSkill_IdOrderByCreatedAtAscIdAsc(id)
                .stream().map(DiscoveredSkillOccurrenceResponse::from).toList();
        return new DiscoveredSkillDetailResponse(
                DiscoveredSkillResponse.from(skill), occurrences);
    }

    @Transactional
    public DiscoveredSkillResponse approve(
            Long adminId, Long discoveredSkillId,
            ApproveDiscoveredSkillRequest request
    ) {
        DiscoveredSkill discovered = findForUpdate(discoveredSkillId);
        requirePending(discovered);
        String normalized = SkillNameNormalizer.normalize(discovered.getSkillName());
        ensureCatalogNameAvailable(normalized, null, null);

        Skill skill = skillRepository.saveAndFlush(new Skill(
                discovered.getSkillName(), request.skillType(), normalizeOptional(request.description())
        ));
        String oldValue = snapshot(discovered);
        discovered.approve(skill, request.reviewNote());
        DiscoveredSkill saved = discoveredRepository.saveAndFlush(discovered);
        writeLog(adminId, "APPROVE_DISCOVERED_SKILL", saved,
                oldValue, snapshot(saved), "Duyệt kỹ năng AI và tạo Skill trong danh mục");
        return DiscoveredSkillResponse.from(saved);
    }

    @Transactional
    public DiscoveredSkillResponse reject(
            Long adminId, Long discoveredSkillId, String reviewNote
    ) {
        DiscoveredSkill discovered = findForUpdate(discoveredSkillId);
        requirePending(discovered);
        String oldValue = snapshot(discovered);
        discovered.reject(reviewNote);
        DiscoveredSkill saved = discoveredRepository.saveAndFlush(discovered);
        writeLog(adminId, "REJECT_DISCOVERED_SKILL", saved,
                oldValue, snapshot(saved), "Từ chối đề xuất kỹ năng AI");
        return DiscoveredSkillResponse.from(saved);
    }

    @Transactional
    public DiscoveredSkillResponse merge(
            Long adminId, Long discoveredSkillId,
            Long targetSkillId, String reviewNote
    ) {
        DiscoveredSkill discovered = findForUpdate(discoveredSkillId);
        requirePending(discovered);
        Skill target = skillRepository.findById(targetSkillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy Skill đích"));
        if (target.getStatus() != SkillStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chỉ có thể gộp vào Skill đang ACTIVE");
        }

        String normalized = SkillNameNormalizer.normalize(discovered.getSkillName());
        boolean duplicateOtherSkill = skillRepository.findAll().stream()
                .filter(item -> !item.getId().equals(target.getId()))
                .anyMatch(item -> normalized.equals(SkillNameNormalizer.normalize(item.getName())));
        if (duplicateOtherSkill) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tên kỹ năng đã thuộc một Skill khác");
        }

        boolean sameAsCanonical = normalized.equals(
                SkillNameNormalizer.normalize(target.getName()));
        if (!sameAsCanonical) {
            var matchingSynonym = synonymRepository.findAll().stream()
                    .filter(item -> normalized.equals(
                            SkillNameNormalizer.normalize(item.getSynonym())))
                    .findFirst();
            if (matchingSynonym.isPresent()) {
                if (!matchingSynonym.get().getSkill().getId().equals(target.getId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Tên kỹ năng đã là synonym của Skill khác");
                }
            } else {
                synonymRepository.saveAndFlush(new SkillSynonym(target, discovered.getSkillName()));
            }
        }

        String oldValue = snapshot(discovered);
        discovered.mergeInto(target, reviewNote);
        DiscoveredSkill saved = discoveredRepository.saveAndFlush(discovered);
        writeLog(adminId, "MERGE_DISCOVERED_SKILL", saved,
                oldValue, snapshot(saved), "Gộp kỹ năng AI vào Skill có sẵn");
        return DiscoveredSkillResponse.from(saved);
    }

    private DiscoveredSkill findForUpdate(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID không hợp lệ");
        }
        return discoveredRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy kỹ năng được phát hiện"));
    }

    private DiscoveredSkill findWithResolvedSkill(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID không hợp lệ");
        }
        return discoveredRepository.findWithResolvedSkillById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy kỹ năng được phát hiện"));
    }

    private void requirePending(DiscoveredSkill skill) {
        if (skill.getStatus() != DiscoveredSkillStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Chỉ đề xuất PENDING mới được duyệt, từ chối hoặc gộp");
        }
    }

    private void ensureCatalogNameAvailable(
            String normalized, Long excludedSkillId, Long excludedSynonymId
    ) {
        boolean duplicateSkill = skillRepository.findAll().stream()
                .filter(s -> excludedSkillId == null || !s.getId().equals(excludedSkillId))
                .anyMatch(s -> normalized.equals(SkillNameNormalizer.normalize(s.getName())));
        if (duplicateSkill) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tên kỹ năng đã tồn tại trong Skill Dictionary");
        }
        boolean duplicateSynonym = synonymRepository.findAll().stream()
                .filter(s -> excludedSynonymId == null || !s.getId().equals(excludedSynonymId))
                .anyMatch(s -> normalized.equals(SkillNameNormalizer.normalize(s.getSynonym())));
        if (duplicateSynonym) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Tên kỹ năng đã tồn tại dưới dạng synonym");
        }
    }

    private void writeLog(Long adminId, String action, DiscoveredSkill skill,
                          String oldValue, String newValue, String description) {
        User actor = userRepository.findById(adminId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Không xác định được tài khoản Admin"));
        adminLogRepository.save(new AdminLog(actor, action,
                AdminLogTargetType.DISCOVERED_SKILL, skill.getId(),
                skill.getSkillName(), oldValue, newValue,
                AdminLogResult.SUCCESS, description));
    }

    private String snapshot(DiscoveredSkill skill) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", skill.getId());
        value.put("skillName", skill.getSkillName());
        value.put("status", skill.getStatus().name());
        value.put("resolvedSkillId", skill.getResolvedSkill() == null ? null : skill.getResolvedSkill().getId());
        value.put("reviewNote", skill.getReviewNote());
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Không thể tạo audit JSON", exception);
        }
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
