package com.course.inventory.entity;

/** 当前商品行的状态、关联和库存，用于持锁后的业务判断。 */
public record ProductStock(long id, long categoryId, Long supplierId, int stock, int status) {}
