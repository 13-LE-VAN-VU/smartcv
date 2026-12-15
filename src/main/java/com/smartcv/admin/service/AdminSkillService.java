package com.smartcv.admin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillSynonym;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AdminSkillService {

    private final SkillRepository skillRepository;
    private final SkillSynonymRepository synonymRepository;
    private final UserRepository userRepository;
    private final AdminLogRepository adminLogRepository;
    private final ObjectMapper objectMapper;

    public AdminSkillService(
            SkillRepository skillRepository,
            SkillSynonymRepository synonymRepository,
            UserRepository userRepository,
            AdminLogRepository adminLogRepository,
            ObjectMapper objectMapper
    ) {
        this.skillRepository = skillRepository;
        this.synonymRepository = synonymRepository;
        this.userRepository = userRepository;
        this.adminLogRepository = adminLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<Skill> search(
            String keyword,
            SkillStatus status,
            SkillType type,
            Pageable pageable
    ) {
        String normalizedKeyword = keyword == null || keyword.isBlank()
                ? null
                : keyword.trim();
        return skillRepository.search(normalizedKeyword, status, type, pageable);
    }

    @Transactional(readOnly = true)
    public Skill getSkill(Long skillId) {
        return findSkill(skillId);
    }

    @Transactional
    public Skill createSkill(Long adminId, String name, SkillType type, String description) {
        String cleanName = validateText(name, 255, "Tên kỹ năng");
        ensureCatalogValueAvailable(cleanName, null, null);

        Skill skill = skillRepository.saveAndFlush(
                new Skill(cleanName, type, normalizeOptional(description))
        );
        writeLog(
                adminId, "CREATE", AdminLogTargetType.SKILL,
                skill.getId(), skill.getName(), null,
                snapshot(skill), "Tạo kỹ năng mới"
        );
        return skill;
    }

    @Transactional
    public Skill updateSkill(
            Long adminId,
            Long skillId,
            String name,
            SkillType type,
            String description
    ) {
        Skill skill = findSkill(skillId);
        String cleanName = validateText(name, 255, "Tên kỹ năng");
        ensureCatalogValueAvailable(cleanName, skillId, null);

        String oldValue = snapshot(skill);
        skill.updateInformation(cleanName, type, normalizeOptional(description));
        Skill saved = skillRepository.saveAndFlush(skill);

        writeLog(
                adminId, "UPDATE", AdminLogTargetType.SKILL,
                saved.getId(), saved.getName(), oldValue,
                snapshot(saved), "Cập nhật thông tin kỹ năng"
        );
        return saved;
    }

    @Transactional
    public Skill changeSkillStatus(
            Long adminId,
            Long skillId,
            SkillStatus status
    ) {
        Skill skill = findSkill(skillId);
        if (status == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Trạng thái không hợp lệ"
            );
        }

        String oldValue = snapshot(skill);
        skill.changeStatus(status);
        Skill saved = skillRepository.saveAndFlush(skill);

        writeLog(
                adminId, "CHANGE_STATUS", AdminLogTargetType.SKILL,
                saved.getId(), saved.getName(), oldValue,
                snapshot(saved), "Thay đổi trạng thái kỹ năng"
        );
        return saved;
    }

    @Transactional(readOnly = true)
    public List<SkillSynonym> getSynonyms(Long skillId) {
        findSkill(skillId);
        return synonymRepository.findAllBySkill_IdOrderBySynonymAsc(skillId);
    }

    @Transactional
    public SkillSynonym createSynonym(
            Long adminId,
            Long skillId,
            String synonymText
    ) {
        Skill skill = findActiveSkill(skillId);
        String cleanSynonym = validateText(synonymText, 255, "Tên đồng nghĩa");
        ensureCatalogValueAvailable(cleanSynonym, null, null);

        SkillSynonym synonym = synonymRepository.saveAndFlush(
                new SkillSynonym(skill, cleanSynonym)
        );
        writeLog(
                adminId, "CREATE", AdminLogTargetType.SKILL_SYNONYM,
                synonym.getId(), synonym.getSynonym(), null,
                synonymSnapshot(synonym), "Thêm tên đồng nghĩa cho kỹ năng"
        );
        return synonym;
    }

    @Transactional
    public SkillSynonym updateSynonym(
            Long adminId,
            Long skillId,
            Long synonymId,
            String synonymText
    ) {
        Skill skill = findActiveSkill(skillId);
        SkillSynonym synonym = findSynonymForSkill(skillId, synonymId);
        String cleanSynonym = validateText(synonymText, 255, "Tên đồng nghĩa");
        ensureCatalogValueAvailable(cleanSynonym, null, synonymId);

        String oldValue = synonymSnapshot(synonym);
        synonym.updateSynonym(cleanSynonym);
        SkillSynonym saved = synonymRepository.saveAndFlush(synonym);

        writeLog(
                adminId, "UPDATE", AdminLogTargetType.SKILL_SYNONYM,
                saved.getId(), saved.getSynonym(), oldValue,
                synonymSnapshot(saved), "Cập nhật tên đồng nghĩa"
        );
        return saved;
    }

    @Transactional
    public void deleteSynonym(Long adminId, Long skillId, Long synonymId) {
        findSkill(skillId);
        SkillSynonym synonym = findSynonymForSkill(skillId, synonymId);
        writeLog(
                adminId, "DELETE", AdminLogTargetType.SKILL_SYNONYM,
                synonym.getId(), synonym.getSynonym(),
                synonymSnapshot(synonym), null,
                "Xóa tên đồng nghĩa"
        );
        synonymRepository.delete(synonym);
    }

    private Skill findSkill(Long skillId) {
        if (skillId == null || skillId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID kỹ năng không hợp lệ");
        }
        return skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy kỹ năng"
                ));
    }

    private Skill findActiveSkill(Long skillId) {
        Skill skill = findSkill(skillId);
        if (skill.getStatus() != SkillStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Không thể thêm hoặc cập nhật synonym cho kỹ năng INACTIVE"
            );
        }
        return skill;
    }

    private SkillSynonym findSynonymForSkill(Long skillId, Long synonymId) {
        SkillSynonym synonym = synonymRepository.findById(synonymId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy tên đồng nghĩa"
                ));
        if (!synonym.getSkill().getId().equals(skillId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Tên đồng nghĩa không thuộc kỹ năng được chỉ định"
            );
        }
        return synonym;
    }

    /**
     * Ngăn một tên xuất hiện đồng thời dưới dạng Skill hoặc Synonym.
     * Việc kiểm tra dùng dữ liệu hiện có; UNIQUE normalized_value trong DB
     * tiếp tục là lớp bảo vệ cuối cùng đối với các Synonym.
     */
    private void ensureCatalogValueAvailable(
            String candidate,
            Long excludedSkillId,
            Long excludedSynonymId
    ) {
        String normalizedCandidate = normalize(candidate);

        boolean duplicateSkill = skillRepository.findAll().stream()
                .filter(skill -> excludedSkillId == null
                        || !skill.getId().equals(excludedSkillId))
                .anyMatch(skill -> normalize(skill.getName()).equals(normalizedCandidate));
        if (duplicateSkill) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tên đã tồn tại trong danh mục kỹ năng"
            );
        }

        boolean duplicateSynonym = synonymRepository.findAll().stream()
                .filter(item -> excludedSynonymId == null
                        || !item.getId().equals(excludedSynonymId))
                .anyMatch(item -> normalize(item.getSynonym()).equals(normalizedCandidate));
        if (duplicateSynonym) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Tên đã tồn tại dưới dạng synonym"
            );
        }
    }

    private void writeLog(
            Long adminId,
            String action,
            AdminLogTargetType targetType,
            Long targetId,
            String targetName,
            String oldValue,
            String newValue,
            String description
    ) {
        User actor = userRepository.findById(adminId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Không xác định được tài khoản Admin"
                ));

        adminLogRepository.save(new AdminLog(
                actor,
                action,
                targetType,
                targetId,
                targetName,
                oldValue,
                newValue,
                AdminLogResult.SUCCESS,
                description
        ));
    }

    private String snapshot(Skill skill) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", skill.getId());
        value.put("name", skill.getName());
        value.put("type", skill.getType().name());
        value.put("status", skill.getStatus().name());
        value.put("description", skill.getDescription());
        return toJson(value);
    }

    private String synonymSnapshot(SkillSynonym synonym) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", synonym.getId());
        value.put("skillId", synonym.getSkill().getId());
        value.put("skillName", synonym.getSkill().getName());
        value.put("synonym", synonym.getSynonym());
        value.put("normalizedValue", synonym.getNormalizedValue());
        return toJson(value);
    }

    private String toJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Không thể tạo dữ liệu audit JSON", exception);
        }
    }

    private static String validateText(String value, int maxLength, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " không được để trống");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " tối đa " + maxLength + " ký tự");
        }
        return trimmed;
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }
}
