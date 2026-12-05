package com.course.inventory.config;

import com.course.inventory.mapper.UserMapper;
import com.course.inventory.security.CredentialDetails;
import com.course.inventory.security.SecurityResponses;
import com.course.inventory.security.SessionAccountFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    @Profile("!bootstrap")
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Profile("!bootstrap")
    AuthenticationManager authenticationManager(UserMapper users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(username -> {
            var row = users.credentialByUsername(username);
            if (row == null) throw new UsernameNotFoundException("账号不存在");
            return new CredentialDetails(row);
        });
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    @Bean
    @Profile("!bootstrap")
    HttpSessionSecurityContextRepository sessionContext() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    @Profile("!bootstrap")
    HttpSessionCsrfTokenRepository csrfTokens() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    @Profile("!bootstrap")
    SecurityFilterChain applicationSecurity(HttpSecurity http, UserMapper users, SecurityResponses errors,
            HttpSessionSecurityContextRepository context, HttpSessionCsrfTokenRepository csrf) throws Exception {
        var csrfHandler = new CsrfTokenRequestAttributeHandler();
        http.securityContext(config -> config.securityContextRepository(context))
            .requestCache(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .csrf(config -> config.csrfTokenRepository(csrf).csrfTokenRequestHandler(csrfHandler))
            .exceptionHandling(config -> config
                .authenticationEntryPoint((request, response, exception) -> errors.unauthenticated(response))
                .accessDeniedHandler((request, response, exception) -> {
                    if (exception instanceof org.springframework.security.web.csrf.CsrfException) {
                        errors.write(response, 403, "CSRF_INVALID", "CSRF 校验失败");
                    } else {
                        errors.write(response, 403, "FORBIDDEN", "权限不足");
                    }
                }))
            .addFilterBefore(new SessionAccountFilter(users, errors), CsrfFilter.class)
            .authorizeHttpRequests(config -> config
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me", "/api/products", "/api/products/{id}",
                    "/api/categories", "/api/suppliers", "/api/stock-in", "/api/stock-out", "/api/inventory",
                    "/api/inventory/warnings", "/api/inventory/{productId}/history",
                    "/api/dashboard/summary", "/api/dashboard/trends", "/api/dashboard/categories")
                    .hasAnyRole("ADMIN", "STAFF")
                .requestMatchers(HttpMethod.POST, "/api/auth/logout", "/api/stock-in", "/api/stock-out")
                    .hasAnyRole("ADMIN", "STAFF")
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/users", "/api/products", "/api/categories", "/api/suppliers")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/users/{id}", "/api/users/{id}/password",
                    "/api/products/{id}", "/api/categories/{id}", "/api/suppliers/{id}").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/users/{id}/status", "/api/products/{id}/status",
                    "/api/suppliers/{id}/status").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/categories/{id}").hasRole("ADMIN")
                .anyRequest().denyAll());
        return http.build();
    }

    @Bean
    @Profile("bootstrap")
    SecurityFilterChain diagnosticSecurity(HttpSecurity http, SecurityResponses errors) throws Exception {
        return http.requestCache(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .exceptionHandling(config -> config.authenticationEntryPoint(
                (request, response, exception) -> errors.unauthenticated(response)))
            .authorizeHttpRequests(config -> config.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                .anyRequest().denyAll())
            .build();
    }
}
