package com.course.inventory.security;

import com.course.inventory.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;

@Component
public class SecurityResponses {

    private final ObjectMapper json;

    public SecurityResponses(ObjectMapper json) {
        this.json = json;
    }

    public void unauthenticated(HttpServletResponse response) throws IOException {
        write(response, 401, "UNAUTHENTICATED", "请重新登录");
    }

    public void write(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getOutputStream(), new ApiResponse<>(status, message, error, null));
    }
}
