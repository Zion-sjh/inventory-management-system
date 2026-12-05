package com.course.inventory.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductView(String id, String productCode, String name, String categoryId,
    String supplierId, String specification, String unit, BigDecimal purchasePrice,
    BigDecimal salePrice, int warningStock, String categoryName, String supplierName,
    int status, int stock, LocalDateTime createdAt, LocalDateTime updatedAt) {}
