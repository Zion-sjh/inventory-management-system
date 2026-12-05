package com.course.inventory.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import org.springframework.http.ResponseEntity;

public record ApiResponse<T>(int code, String message, @JsonInclude(JsonInclude.Include.NON_NULL) String error, T data) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(200, "操作成功", null, data);
    }

    public static <T> ResponseEntity<ApiResponse<T>> created(T data) {
        return ResponseEntity.status(201).body(new ApiResponse<>(201, "操作成功", null, data));
    }

    public record Page<T>(List<T> items, int page, int pageSize, long total) {}
}
