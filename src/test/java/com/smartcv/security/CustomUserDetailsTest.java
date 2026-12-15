package com.smartcv.security;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {

    @Test
    void activeUserIsNotLocked() {
        User user = new User("Test", "testuser", "test@example.com", "hash", UserRole.USER);
        user.changeStatus(UserStatus.ACTIVE);
        assertTrue(new CustomUserDetails(user).isAccountNonLocked());
    }

    @Test
    void blockedUserIsLocked() {
        User user = new User("Test", "testuser", "test@example.com", "hash", UserRole.USER);
        user.changeStatus(UserStatus.BLOCKED);
        assertFalse(new CustomUserDetails(user).isAccountNonLocked());
    }

    @Test
    void authoritiesMustUseSpringRolePrefix() {
        User user = new User("Test", "admin", "admin@example.com", "hash", UserRole.ADMIN);
        CustomUserDetails details = new CustomUserDetails(user);
        assertEquals("ROLE_ADMIN", details.getAuthorities().iterator().next().getAuthority());
    }
}
