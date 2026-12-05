package com.course.inventory.security;

import com.course.inventory.mapper.UserMapper;
import com.course.inventory.entity.UserCredential;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class SessionAccountFilter extends OncePerRequestFilter {

    private final UserMapper users;
    private final SecurityResponses responses;

    public SessionAccountFilter(UserMapper users, SecurityResponses responses) {
        this.users = users;
        this.responses = responses;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return switch (request.getServletPath()) {
            case "/api/health", "/api/auth/csrf", "/api/auth/login" -> true;
            default -> false;
        };
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof SessionAccount saved) {
            UserCredential row;
            try {
                row = users.credentialById(saved.id());
            } catch (DataAccessResourceFailureException exception) {
                responses.write(response, 503, "DATABASE_UNAVAILABLE", "数据库暂不可用");
                return;
            } catch (DataAccessException exception) {
                responses.write(response, 500, "INTERNAL_ERROR", "服务暂不可用");
                return;
            }
            SessionAccount current = row == null ? null : SessionAccount.from(row);
            if (current == null || row.status() != 1 || !current.passwordVersion().equals(saved.passwordVersion())) {
                var session = request.getSession(false);
                if (session != null) session.invalidate();
                SecurityContextHolder.clearContext();
                responses.unauthenticated(response);
                return;
            }
            // 每次请求使用数据库当前角色，不修改会话中跨线程共享的 Context。
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(current.authentication());
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }
}
