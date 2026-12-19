package com.smartcv.persistence.repository.account;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    /**
     * Tìm kiếm tài khoản USER cho khu vực quản trị.
     * Không trả về tài khoản ADMIN trong danh sách quản lý User.
     */
    @Query(
            value = """
                    SELECT u
                    FROM User u
                    WHERE u.role = com.smartcv.persistence.entity.account.UserRole.USER
                      AND (:keyword IS NULL
                           OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(u.fullName, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:status IS NULL OR u.status = :status)
                    """,
            countQuery = """
                    SELECT COUNT(u)
                    FROM User u
                    WHERE u.role = com.smartcv.persistence.entity.account.UserRole.USER
                      AND (:keyword IS NULL
                           OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                           OR LOWER(COALESCE(u.fullName, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
                      AND (:status IS NULL OR u.status = :status)
                    """
    )
    Page<User> searchAdminUsers(
            @Param("keyword") String keyword,
            @Param("status") UserStatus status,
            Pageable pageable
    );

    /**
     * Khóa bản ghi khi thay đổi trạng thái để tránh hai thao tác quản trị
     * đồng thời ghi đè trạng thái của nhau.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") Long userId);
}
