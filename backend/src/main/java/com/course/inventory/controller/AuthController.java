package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.dto.UserRequests;
import com.course.inventory.security.SessionAccount;
import com.course.inventory.service.AuthService;
import com.course.inventory.vo.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final HttpSessionSecurityContextRepository contextRepository;
    private final HttpSessionCsrfTokenRepository csrfRepository;

    public AuthController(AuthService auth, HttpSessionSecurityContextRepository contextRepository,
            HttpSessionCsrfTokenRepository csrfRepository) {
        this.auth = auth;
        this.contextRepository = contextRepository;
        this.csrfRepository = csrfRepository;
    }

    @GetMapping("/csrf")
    public ApiResponse<Map<String, String>> csrf(CsrfToken token, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ApiResponse.ok(Map.of("token", token.getToken(), "headerName", token.getHeaderName()));
    }

    @PostMapping("/login")
    public ApiResponse<UserView> login(@Valid @RequestBody UserRequests.Login body,
            HttpServletRequest request, HttpServletResponse response) {
        SessionAccount account = auth.authenticate(body);
        var authentication = account.authentication();
        new ChangeSessionIdAuthenticationStrategy().onAuthentication(authentication, request, response);
        new CsrfAuthenticationStrategy(csrfRepository).onAuthentication(authentication, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return ApiResponse.ok(account.user());
    }

    @GetMapping("/me")
    public ApiResponse<UserView> me(@AuthenticationPrincipal SessionAccount account) {
        return ApiResponse.ok(account.user());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        new CookieClearingLogoutHandler("JSESSIONID").logout(request, response, authentication);
        return ApiResponse.ok(null);
    }
}
