package com.course.inventory.vo;

import java.time.LocalDateTime;

public record CategoryView(String id, String name, String description,
    int status, LocalDateTime createdAt, LocalDateTime updatedAt) {}
