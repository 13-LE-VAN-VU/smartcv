package com.smartcv.admin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.entity.audit.AdminLog;
import com.smartcv.persistence.entity.audit.AdminLogTargetType;
import com.smartcv.persistence.repository.account.UserRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    private static final Long ADMIN_ID = 7L;
    private static final Long USER_ID = 15L;

    @Mock private UserRepository userRepository;
    @Mock private AdminLogRepository adminLogRepository;

    private AdminUserService service;
    private User admin;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AdminUserService(
                userRepository,
                adminLogRepository,
                new ObjectMapper()
        );
        admin = new User("Admin", "admin01", "admin@example.com", "hash", UserRole.ADMIN);
        user = new User("Nguyen Van A", "user01", "user@example.com", "hash");
        org.springframework.test.util.ReflectionTestUtils.setField(admin, "id", ADMIN_ID);
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", USER_ID);
    }

    @Test
    void searchUsersShouldMapSafeUserFields() {
        when(userRepository.searchAdminUsers(
                eq("nguyen"), isNull(), any()
        )).thenReturn(new PageImpl<>(List.of(user)));

        var result = service.searchUsers(
                " nguyen ",
                null,
                PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt")))
        );

        assertEquals(1, result.getTotalElements());
        assertEquals(USER_ID, result.getContent().getFirst().id());
        assertEquals("user01", result.getContent().getFirst().username());
        assertEquals(UserRole.USER, result.getContent().getFirst().role());
        assertEquals(UserStatus.ACTIVE, result.getContent().getFirst().status());
        assertFalse(result.getContent().getFirst().toString().contains("hash"));
        verify(userRepository).searchAdminUsers("nguyen", null,
                PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt"))));
    }

    @Test
    void getUserShouldReturnNotFoundForAdminAccount() {
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getUser(ADMIN_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void blockUserShouldChangeStatusAndWriteAuditLog() {
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        var result = service.changeUserStatus(
                ADMIN_ID, USER_ID, UserStatus.BLOCKED
        );

        assertEquals(UserStatus.BLOCKED, result.status());
        ArgumentCaptor<AdminLog> captor = ArgumentCaptor.forClass(AdminLog.class);
        verify(adminLogRepository).save(captor.capture());
        AdminLog log = captor.getValue();
        assertEquals(AdminLogTargetType.USER, log.getTargetType());
        assertEquals("BLOCK_USER", log.getActionType());
        assertEquals(USER_ID, log.getTargetId());
        assertTrue(log.getOldValue().contains("ACTIVE"));
        assertTrue(log.getNewValue().contains("BLOCKED"));
    }

    @Test
    void unblockUserShouldWriteAuditLog() {
        user.changeStatus(UserStatus.BLOCKED);
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        var result = service.changeUserStatus(
                ADMIN_ID, USER_ID, UserStatus.ACTIVE
        );

        assertEquals(UserStatus.ACTIVE, result.status());
        ArgumentCaptor<AdminLog> captor = ArgumentCaptor.forClass(AdminLog.class);
        verify(adminLogRepository).save(captor.capture());
        assertEquals("UNBLOCK_USER", captor.getValue().getActionType());
        assertTrue(captor.getValue().getOldValue().contains("BLOCKED"));
        assertTrue(captor.getValue().getNewValue().contains("ACTIVE"));
    }

    @Test
    void shouldRejectAdminChangingOwnStatus() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, ADMIN_ID, UserStatus.BLOCKED)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verifyNoInteractions(userRepository, adminLogRepository);
    }

    @Test
    void shouldRejectChangingAnotherAdminStatus() {
        User anotherAdmin = new User(
                "Other Admin", "admin02", "admin2@example.com", "hash", UserRole.ADMIN
        );
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(anotherAdmin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, 22L, UserStatus.BLOCKED)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void shouldRejectWhenAdminActorIsNotActiveAdmin() {
        admin.changeStatus(UserStatus.BLOCKED);
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, USER_ID, UserStatus.BLOCKED)
        );

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(userRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void shouldNotWriteAuditWhenStatusIsAlreadyRequestedValue() {
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));

        var result = service.changeUserStatus(
                ADMIN_ID, USER_ID, UserStatus.ACTIVE
        );

        assertEquals(UserStatus.ACTIVE, result.status());
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(adminLogRepository);
    }

    @Test
    void shouldReturnNotFoundForMissingUser() {
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, USER_ID, UserStatus.BLOCKED)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectInvalidIdsAndNullStatus() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, 0L, UserStatus.BLOCKED)
        ).getStatusCode());

        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
                ResponseStatusException.class,
                () -> service.changeUserStatus(ADMIN_ID, USER_ID, null)
        ).getStatusCode());
    }
}
