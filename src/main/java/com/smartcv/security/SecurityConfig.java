package com.smartcv.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.smartcv.persistence.repository.account.UserRepository;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;

import org.springframework.util.StringUtils;

import java.util.List;
import java.util.function.Supplier;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Cung cấp AuthenticationManager dùng chung.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * Lưu SecurityContext vào HTTP Session.
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * CSRF token được lưu trong cookie.
     */
    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository() {

        CookieCsrfTokenRepository repository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        repository.setCookiePath("/");

        return repository;
    }

    /**
     * Chiến lược xử lý Session sau khi xác thực thành công.
     *
     * 1. Thay đổi Session ID.
     * 2. Xóa CSRF token cũ.
     */
    @Bean
    public SessionAuthenticationStrategy sessionAuthenticationStrategy(
            CookieCsrfTokenRepository csrfTokenRepository
    ) {

        ChangeSessionIdAuthenticationStrategy sessionFixationStrategy =
                new ChangeSessionIdAuthenticationStrategy();

        CsrfAuthenticationStrategy csrfAuthenticationStrategy =
                new CsrfAuthenticationStrategy(csrfTokenRepository);

        csrfAuthenticationStrategy.setRequestHandler(
                new SpaCsrfTokenRequestHandler()
        );

        return new CompositeSessionAuthenticationStrategy(
                List.of(
                        sessionFixationStrategy,
                        csrfAuthenticationStrategy
                )
        );
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            CookieCsrfTokenRepository csrfTokenRepository,
            UserRepository userRepository
    ) throws Exception {

        http
                // Revalidate the session principal before CSRF/authorization checks.
                .addFilterBefore(
                        new CurrentUserAuthorizationFilter(
                                userRepository, securityContextRepository
                        ),
                        CsrfFilter.class
                )

                // 1. CSRF Protection.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(
                                new SpaCsrfTokenRequestHandler()
                        )
                )

                // 2. SecurityContext.
                .securityContext(context -> context
                        .securityContextRepository(
                                securityContextRepository
                        )
                        .requireExplicitSave(true)
                )

                // 3. Session Management.
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.IF_REQUIRED
                        )
                        .sessionFixation(fixation -> fixation
                                .changeSessionId()
                        )
                )

                // 4. Phân quyền.
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/login.html",
                                "/register.html",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico",
                                "/error",
                                "/api/auth/**"
                        ).permitAll()

                        .anyRequest().authenticated()
                )

                // 5. Không sử dụng Form Login.
                .formLogin(form -> form.disable())

                // Không sử dụng HTTP Basic.
                .httpBasic(basic -> basic.disable())

                // Logout được triển khai bằng REST API.
                .logout(logout -> logout.disable())

                // 6. Xử lý lỗi xác thực và phân quyền.
                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                new HttpStatusEntryPoint(
                                        HttpStatus.UNAUTHORIZED
                                )
                        )

                        .accessDeniedHandler(
                                (request, response, accessDeniedException) ->
                                        response.sendError(
                                                HttpStatus.FORBIDDEN.value()
                                        )
                        )
                );

        return http.build();
    }

    /**
     * Xử lý CSRF token cho SPA sử dụng Fetch API.
     *
     * - Cookie có thể được JavaScript đọc.
     * - Header X-XSRF-TOKEN sử dụng token dạng thông thường.
     * - Request attribute sử dụng XOR để hỗ trợ BREACH protection.
     */
    private static final class SpaCsrfTokenRequestHandler
            implements CsrfTokenRequestHandler {

        private final CsrfTokenRequestHandler plainHandler =
                new CsrfTokenRequestAttributeHandler();

        private final CsrfTokenRequestHandler xorHandler =
                new XorCsrfTokenRequestAttributeHandler();

        @Override
        public void handle(
                HttpServletRequest request,
                HttpServletResponse response,
                Supplier<CsrfToken> csrfToken
        ) {

            xorHandler.handle(request, response, csrfToken);

            // Buộc tạo token để cookie được gửi về trình duyệt.
            csrfToken.get();
        }

        @Override
        public String resolveCsrfTokenValue(
                HttpServletRequest request,
                CsrfToken csrfToken
        ) {

            String headerValue = request.getHeader(
                    csrfToken.getHeaderName()
            );

            if (StringUtils.hasText(headerValue)) {
                return plainHandler.resolveCsrfTokenValue(
                        request,
                        csrfToken
                );
            }

            return xorHandler.resolveCsrfTokenValue(
                    request,
                    csrfToken
            );
        }
    }
}
