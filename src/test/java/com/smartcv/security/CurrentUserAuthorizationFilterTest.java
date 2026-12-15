package com.smartcv.security;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserRole;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.repository.account.UserRepository;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentUserAuthorizationFilterTest {

    private UserRepository userRepository;
    private CurrentUserAuthorizationFilter filter;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        filter = new CurrentUserAuthorizationFilter(
                userRepository,
                new HttpSessionSecurityContextRepository()
        );
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void activeAdminWhoseRoleWasDowngradedMustReceiveFreshUserAuthority() throws Exception {
        User staleAdmin = user(UserRole.ADMIN, UserStatus.ACTIVE);
        User latestUser = user(UserRole.USER, UserStatus.ACTIVE);
        when(userRepository.findById(7L)).thenReturn(Optional.of(latestUser));
        authenticate(staleAdmin);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(new MockHttpSession());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        CustomUserDetails principal = (CustomUserDetails)
                SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertEquals("USER", principal.getRole());
        assertTrue(principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_USER")));
        assertFalse(principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void blockedAccountMustInvalidateSessionAndReturnUnauthorized() throws Exception {
        when(userRepository.findById(7L)).thenReturn(
                Optional.of(user(UserRole.ADMIN, UserStatus.BLOCKED)));
        authenticate(user(UserRole.ADMIN, UserStatus.ACTIVE));

        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> fail("Chain must not continue"));

        assertEquals(401, response.getStatus());
        assertTrue(session.isInvalid());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void deletedAccountMustInvalidateSessionAndReturnUnauthorized() throws Exception {
        when(userRepository.findById(7L)).thenReturn(Optional.empty());
        authenticate(user(UserRole.USER, UserStatus.ACTIVE));

        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> fail("Chain must not continue"));

        assertEquals(401, response.getStatus());
        assertTrue(session.isInvalid());
    }

    @Test
    void databaseFailureMustFailClosedAndReturnServiceUnavailable() throws Exception {
        when(userRepository.findById(7L)).thenThrow(new IllegalStateException("database unavailable"));
        authenticate(user(UserRole.USER, UserStatus.ACTIVE));

        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> fail("Chain must not continue"));

        assertEquals(503, response.getStatus());
        assertTrue(session.isInvalid());
    }

    private void authenticate(User user) {
        CustomUserDetails principal = new CustomUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        principal, null, principal.getAuthorities()
                )
        );
    }

    private User user(UserRole role, UserStatus status) throws Exception {
        User user = new User("Tester", "tester", "tester@example.com", "{bcrypt}hash", role);
        var id = User.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(user, 7L);
        user.changeStatus(status);
        return user;
    }
}
