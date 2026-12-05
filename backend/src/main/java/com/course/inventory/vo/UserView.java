package com.course.inventory.vo;

import java.time.LocalDateTime;

public record UserView(String id, String username, String realName, String role, int status,
                       LocalDateTime createdAt, LocalDateTime updatedAt) {}
