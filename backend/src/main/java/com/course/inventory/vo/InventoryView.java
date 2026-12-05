package com.course.inventory.vo;

import java.time.LocalDateTime;

public record InventoryView(String id, String productCode, String name, String categoryId,
    String categoryName, String unit, int stock, int warningStock, int status,
    String stockStatus, LocalDateTime updatedAt) {}
