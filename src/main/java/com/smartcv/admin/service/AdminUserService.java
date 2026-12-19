package com.smartcv.admin.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.admin.dto.AdminUserResponse;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final AdminLogRepository adminLogRepository;
    private final ObjectMapper objectMapper;

    public AdminUserService(
            UserRepository userRepository,
            AdminLogRepository adminLogRepository,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.adminLogRepository = adminLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> searchUsers(
            String keyword,
            UserStatus status,
            Pageable pageable
    ) {
        String normalizedKeyword = keyword == null || keyword.isBlank()
                ? null
                : keyword.trim();

        return userRepository.searchAdminUsers(
                normalizedKeyword,
                status,
                pageable
        ).map(AdminUserResponse::from);
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long userId) {
        return AdminUserResponse.from(findManagedUser(userId));
    }

    @Transactional
    public AdminUserResponse changeUserStatus(
            Long adminId,
            Long targetUserId,
            UserStatus newStatus
    ) {
        validatePositiveId(adminId, "Admin ID");
        validatePositiveId(targetUserId, "User ID");

        if (adminId.equals(targetUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Admin không thể tự thay đổi trạng thái tài khoản của mình"
            );
        }

        if (newStatus == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Trạng thái không hợp lệ"
            );
        }

        User actor = userRepository.findById(adminId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Không xác định được tài khoản Admin"
                ));

        if (actor.getRole() != UserRole.ADMIN
                || actor.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Tài khoản không có quyền thực hiện thao tác này"
            );
        }

        User target = userRepository.findByIdForUpdate(targetUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy người dùng"
                ));

        if (target.getRole() != UserRole.USER) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Chỉ được khóa hoặc mở khóa tài khoản có vai trò USER"
            );
        }

        UserStatus oldStatus = target.getStatus();
        if (oldStatus == newStatus) {
            return AdminUserResponse.from(target);
        }

        target.changeStatus(newStatus);
        User saved = userRepository.saveAndFlush(target);

        writeAuditLog(actor, saved, oldStatus, newStatus);
        return AdminUserResponse.from(saved);
    }

    private User findManagedUser(Long userId) {
        validatePositiveId(userId, "User ID");

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy người dùng"
                ));

        if (user.getRole() != UserRole.USER) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy người dùng"
            );
        }

        return user;
    }

    private void writeAuditLog(
            User actor,
            User target,
            UserStatus oldStatus,
            UserStatus newStatus
    ) {
        String actionType = newStatus == UserStatus.BLOCKED
                ? "BLOCK_USER"
                : "UNBLOCK_USER";

        adminLogRepository.save(new AdminLog(
                actor,
                actionType,
                AdminLogTargetType.USER,
                target.getId(),
                target.getUsername(),
                snapshot(oldStatus),
                snapshot(newStatus),
                AdminLogResult.SUCCESS,
                newStatus == UserStatus.BLOCKED
                        ? "Khóa tài khoản người dùng"
                        : "Mở khóa tài khoản người dùng"
        ));
    }

    private String snapshot(UserStatus status) {
        Map<String, String> value = new LinkedHashMap<>();
        value.put("status", status.name());

        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Không thể tạo dữ liệu audit JSON",
                    exception
            );
        }
    }

    private static void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " không hợp lệ"
            );
        }
    }
}
