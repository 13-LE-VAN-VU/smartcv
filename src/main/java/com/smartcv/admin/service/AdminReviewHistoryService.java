package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.admin.dto.AdminReviewAction;
import com.smartcv.admin.dto.AdminReviewHistoryResponse;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class AdminReviewHistoryService {

    private static final List<String> ALLOWED_ACTIONS = Arrays.stream(AdminReviewAction.values())
            .map(Enum::name)
            .toList();
    private static final Set<String> ALLOWED_ACTION_SET = Set.copyOf(ALLOWED_ACTIONS);

    private final AdminLogRepository adminLogRepository;
    private final ObjectMapper objectMapper;

    public AdminReviewHistoryService(
            AdminLogRepository adminLogRepository, ObjectMapper objectMapper
    ) {
        this.adminLogRepository = adminLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<AdminReviewHistoryResponse> search(
            String actionType,
            String actorKeyword,
            String skillKeyword,
            LocalDate from,
            LocalDate to,
            AdminLogResult result,
            Pageable pageable
    ) {
        String normalizedAction = normalize(actionType);
        if (normalizedAction != null && !ALLOWED_ACTION_SET.contains(normalizedAction)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Action type không thuộc phạm vi AI Skill Suggestions");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được sau ngày kết thúc");
        }

        LocalDateTime fromTime = from == null ? null : from.atStartOfDay();
        LocalDateTime toTimeExclusive = to == null ? null : to.plusDays(1).atStartOfDay();

        return adminLogRepository.searchDiscoveredSkillReviewHistory(
                        AdminLogTargetType.DISCOVERED_SKILL,
                        ALLOWED_ACTIONS,
                        normalizedAction,
                        normalize(actorKeyword),
                        normalize(skillKeyword),
                        fromTime,
                        toTimeExclusive,
                        result,
                        pageable)
                .map(this::toResponse);
    }

    private AdminReviewHistoryResponse toResponse(AdminLog log) {
        JsonNode snapshot = readSnapshot(log.getNewValue());
        String reviewNote = textOrNull(snapshot, "reviewNote");
        String resultingStatus = textOrNull(snapshot, "status");
        Long resolvedSkillId = longOrNull(snapshot, "resolvedSkillId");

        return new AdminReviewHistoryResponse(
                log.getId(),
                log.getActor().getUsername(),
                log.getActor().getFullName(),
                log.getActionType(),
                log.getTargetId(),
                log.getTargetNameSnapshot(),
                log.getResult(),
                log.getDescription(),
                reviewNote,
                resultingStatus,
                resolvedSkillId,
                log.getCreatedAt()
        );
    }

    private JsonNode readSnapshot(String json) {
        if (json == null || json.isBlank()) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception ignored) {
            // Audit history vẫn phải hiển thị được nếu snapshot cũ không hợp lệ.
            return objectMapper.createObjectNode();
        }
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static Long longOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || !value.canConvertToLong()
                ? null : value.longValue();
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
