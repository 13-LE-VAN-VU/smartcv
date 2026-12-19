package com.smartcv.user.service;

import com.smartcv.auth.dto.response.CurrentUserResponse;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.user.dto.request.UpdateProfileRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(Long userId) {
        return CurrentUserResponse.from(findUser(userId));
    }

    @Transactional
    public CurrentUserResponse updateFullName(
            Long userId,
            UpdateProfileRequest request
    ) {
        User user = findUser(userId);
        String fullName = request == null || request.fullName() == null
                ? ""
                : request.fullName().trim();

        // DTO đã kiểm tra dữ liệu; kiểm tra lại tại service để bảo vệ business layer.
        if (fullName.isBlank() || fullName.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Họ và tên phải có từ 1 đến 100 ký tự"
            );
        }

        user.changeFullName(fullName);
        User savedUser = userRepository.save(user);
        return CurrentUserResponse.from(savedUser);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy tài khoản"
                ));
    }
}
