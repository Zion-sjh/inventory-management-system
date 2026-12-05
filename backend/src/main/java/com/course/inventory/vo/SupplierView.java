package com.course.inventory.vo;

import java.time.LocalDateTime;

public record SupplierView(String id, String name, String contactPerson, String phone, String address, String remark,
    int status, LocalDateTime createdAt, LocalDateTime updatedAt) {}
