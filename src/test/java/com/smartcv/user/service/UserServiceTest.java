package com.smartcv.user.service;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.user.dto.request.UpdateProfileRequest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void updateFullNameShouldTrimAndChangeOnlyFullName() {
        User user = new User(
                "Old Name", "user01", "user@example.com", "password-hash", UserRole.USER
        );
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        var response = userService.updateFullName(
                10L, new UpdateProfileRequest("  Nguyen Van A  ")
        );

        assertEquals("Nguyen Van A", response.fullName());
        assertEquals("user01", response.username());
        assertEquals("user@example.com", response.email());
        assertEquals("USER", response.role());
        assertEquals("Nguyen Van A", user.getFullName());
        assertEquals("user01", user.getUsername());
        assertEquals("user@example.com", user.getEmail());
        assertEquals(UserRole.USER, user.getRole());
        verify(userRepository).save(user);
    }

    @Test
    void getCurrentUserShouldReturnFullNameAndSafeFields() {
        User user = new User(
                "Nguyen Van B", "user02", "b@example.com", "secret-hash", UserRole.USER
        );
        when(userRepository.findById(11L)).thenReturn(Optional.of(user));

        var response = userService.getCurrentUser(11L);

        assertEquals("Nguyen Van B", response.fullName());
        assertEquals("user02", response.username());
        assertEquals("b@example.com", response.email());
        assertEquals("USER", response.role());
    }

    @Test
    void missingUserShouldReturnNotFound() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.getCurrentUser(404L)
        );

        assertEquals(404, exception.getStatusCode().value());
        verify(userRepository, never()).save(any());
    }
}
