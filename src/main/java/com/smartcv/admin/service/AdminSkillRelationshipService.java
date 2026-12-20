package com.smartcv.admin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.entity.skill.*;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.SkillRelationshipRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminSkillRelationshipService {

    private final SkillRelationshipRepository relationshipRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final AdminLogRepository adminLogRepository;
    private final ObjectMapper objectMapper;

    public AdminSkillRelationshipService(
            SkillRelationshipRepository relationshipRepository,
            SkillRepository skillRepository,
            UserRepository userRepository,
            AdminLogRepository adminLogRepository,
            ObjectMapper objectMapper
    ) {
        this.relationshipRepository = relationshipRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.adminLogRepository = adminLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<SkillRelationship> list() {
        return relationshipRepository.findAllByOrderByPriorityAscIdAsc();
    }

    @Transactional
    public SkillRelationship create(
            Long adminId, Long requiredId, Long candidateId,
            String type, String rationale, Integer priority
    ) {
        Skill required = findActiveHardSkill(requiredId);
        Skill candidate = findActiveHardSkill(candidateId);
        validatePair(requiredId, candidateId);
        if (relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_Id(requiredId, candidateId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Quan hệ kỹ năng này đã tồn tại");
        }

        SkillRelationship saved = relationshipRepository.saveAndFlush(
                new SkillRelationship(required, candidate, type, rationale, priority)
        );
        writeLog(adminId, "CREATE", saved, null, snapshot(saved), "Tạo quan hệ kỹ năng");
        return saved;
    }

    @Transactional
    public SkillRelationship update(
            Long adminId, Long relationshipId, Long requiredId, Long candidateId,
            String type, String rationale, Integer priority
    ) {
        SkillRelationship relationship = findRelationship(relationshipId);
        Skill required = findActiveHardSkill(requiredId);
        Skill candidate = findActiveHardSkill(candidateId);
        validatePair(requiredId, candidateId);

        if (relationshipRepository.existsByRequiredSkill_IdAndCandidateSkill_IdAndIdNot(
                requiredId, candidateId, relationshipId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Quan hệ kỹ năng này đã tồn tại");
        }

        String oldValue = snapshot(relationship);
        // Entity không cho phép đổi cặp để tránh vô tình tái sử dụng một ID audit.
        if (!relationship.getRequiredSkill().getId().equals(requiredId)
                || !relationship.getCandidateSkill().getId().equals(candidateId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không hỗ trợ đổi hai kỹ năng của quan hệ hiện có; hãy tạo quan hệ mới rồi ngừng quan hệ cũ"
            );
        }
        relationship.updateDetails(type, rationale, priority);
        SkillRelationship saved = relationshipRepository.saveAndFlush(relationship);
        writeLog(adminId, "UPDATE", saved, oldValue, snapshot(saved), "Cập nhật quan hệ kỹ năng");
        return saved;
    }

    @Transactional
    public SkillRelationship changeStatus(Long adminId, Long relationshipId, SkillRelationshipStatus status) {
        if (status == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ");
        }
        SkillRelationship relationship = findRelationship(relationshipId);
        if (status == SkillRelationshipStatus.ACTIVE) {
            findActiveHardSkill(relationship.getRequiredSkill().getId());
            findActiveHardSkill(relationship.getCandidateSkill().getId());
        }
        String oldValue = snapshot(relationship);
        relationship.changeStatus(status);
        SkillRelationship saved = relationshipRepository.saveAndFlush(relationship);
        writeLog(adminId, "CHANGE_STATUS", saved, oldValue, snapshot(saved), "Thay đổi trạng thái quan hệ kỹ năng");
        return saved;
    }

    @Transactional
    public void delete(Long adminId, Long relationshipId) {
        SkillRelationship relationship = findRelationship(relationshipId);
        writeLog(adminId, "DELETE", relationship, snapshot(relationship), null, "Xóa quan hệ kỹ năng");
        relationshipRepository.delete(relationship);
    }

    private SkillRelationship findRelationship(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID quan hệ không hợp lệ");
        }
        return relationshipRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy quan hệ kỹ năng"));
    }

    private Skill findActiveHardSkill(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID kỹ năng không hợp lệ");
        }
        Skill skill = skillRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy kỹ năng"));
        if (skill.getStatus() != SkillStatus.ACTIVE || skill.getType() != SkillType.HARD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Hai kỹ năng phải là HARD và đang ACTIVE");
        }
        return skill;
    }

    private void validatePair(Long requiredId, Long candidateId) {
        if (requiredId.equals(candidateId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể tạo quan hệ với chính kỹ năng đó");
        }
    }

    private void writeLog(Long adminId, String action, SkillRelationship relationship,
                          String oldValue, String newValue, String description) {
        User actor = userRepository.findById(adminId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Không xác định được tài khoản Admin"));
        adminLogRepository.save(new AdminLog(
                actor, action, AdminLogTargetType.SKILL_RELATIONSHIP,
                relationship.getId(),
                relationship.getRequiredSkill().getName() + " ← " + relationship.getCandidateSkill().getName(),
                oldValue, newValue, AdminLogResult.SUCCESS, description
        ));
    }

    private String snapshot(SkillRelationship relationship) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", relationship.getId());
        value.put("requiredSkillId", relationship.getRequiredSkill().getId());
        value.put("requiredSkillName", relationship.getRequiredSkill().getName());
        value.put("candidateSkillId", relationship.getCandidateSkill().getId());
        value.put("candidateSkillName", relationship.getCandidateSkill().getName());
        value.put("relationshipType", relationship.getRelationshipType());
        value.put("rationale", relationship.getRationale());
        value.put("priority", relationship.getPriority());
        value.put("status", relationship.getStatus());
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Không thể tạo dữ liệu audit JSON", exception);
        }
    }
}
