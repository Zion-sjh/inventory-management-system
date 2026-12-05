package com.course.inventory.service;

import com.course.inventory.dto.UserRequests;
import com.course.inventory.exception.ApiProblem;
import com.course.inventory.security.CredentialDetails;
import com.course.inventory.security.SessionAccount;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
@Profile("!bootstrap")
public class AuthService {

    private final AuthenticationManager authenticationManager;

    public AuthService(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    public SessionAccount authenticate(UserRequests.Login request) {
        UserRequests.checkPasswordBytes(request.password());
        try {
            var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password());
            var auth = authenticationManager.authenticate(credentials);
            return SessionAccount.from(((CredentialDetails) auth.getPrincipal()).row());
        } catch (AuthenticationServiceException exception) {
            throw new ApiProblem(503, "DATABASE_UNAVAILABLE", "认证服务暂不可用");
        } catch (AuthenticationException exception) {
            throw new ApiProblem(401, "INVALID_CREDENTIALS", "账号或密码无效");
        }
    }
}
