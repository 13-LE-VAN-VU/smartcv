package com.smartcv.security;

import com.smartcv.persistence.entity.account.User;
import com.smartcv.persistence.entity.account.UserStatus;
import com.smartcv.persistence.repository.account.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Revalidates the account behind an authenticated HTTP session on every request.
 * This makes account blocking and role changes effective without requiring re-login.
 */
public class CurrentUserAuthorizationFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    public CurrentUserAuthorizationFilter(
            UserRepository userRepository,
            SecurityContextRepository securityContextRepository
    ) {
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        Authentication currentAuthentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (currentAuthentication == null
                || !currentAuthentication.isAuthenticated()
                || !(currentAuthentication.getPrincipal() instanceof CustomUserDetails currentUser)) {
            filterChain.doFilter(request, response);
            return;
        }

        final User latestUser;
        try {
            latestUser = userRepository.findById(currentUser.getUserId()).orElse(null);
        } catch (RuntimeException exception) {
            invalidateSession(request);
            SecurityContextHolder.clearContext();
            response.sendError(
                    HttpStatus.SERVICE_UNAVAILABLE.value(),
                    "Không thể xác minh trạng thái tài khoản. Vui lòng thử lại."
            );
            return;
        }

        if (latestUser == null || latestUser.getStatus() != UserStatus.ACTIVE) {
            invalidateSession(request);
            SecurityContextHolder.clearContext();
            response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại."
            );
            return;
        }

        // Replace the stale principal and authorities with the current database values.
        CustomUserDetails refreshedPrincipal = new CustomUserDetails(latestUser);
        UsernamePasswordAuthenticationToken refreshedAuthentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        refreshedPrincipal,
                        null,
                        refreshedPrincipal.getAuthorities()
                );
        refreshedAuthentication.setDetails(currentAuthentication.getDetails());

        SecurityContext refreshedContext = SecurityContextHolder.createEmptyContext();
        refreshedContext.setAuthentication(refreshedAuthentication);
        SecurityContextHolder.setContext(refreshedContext);
        securityContextRepository.saveContext(refreshedContext, request, response);

        filterChain.doFilter(request, response);
    }

    private void invalidateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // Session was already invalidated by another component.
            }
        }
    }
}
