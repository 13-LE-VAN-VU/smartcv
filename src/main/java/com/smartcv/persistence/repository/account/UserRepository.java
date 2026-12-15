package com.smartcv.persistence.repository.account;

import com.smartcv.persistence.entity.account.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // Tìm tài khoản theo username
    Optional<User> findByUsernameIgnoreCase(String username);

    // Tìm tài khoản theo email
    Optional<User> findByEmailIgnoreCase(String email);

    // Đăng nhập bằng username hoặc email
    Optional<User> findByUsernameIgnoreCaseOrEmailIgnoreCase(
            String username,
            String email
    );

    // Kiểm tra username đã tồn tại
    boolean existsByUsernameIgnoreCase(String username);

    // Kiểm tra email đã tồn tại
    boolean existsByEmailIgnoreCase(String email);
}