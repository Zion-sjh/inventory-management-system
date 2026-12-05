package com.course.inventory.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;

public record StockRecordView(String id, String recordNo, String productId, String productCode, String productName,
    int quantity, String operatorId, String operatorName, String remark, LocalDateTime createdAt,
    String type, String supplierId, String supplierName, String reason,
    @JsonInclude(JsonInclude.Include.NON_NULL) Integer currentStock) {

    public StockRecordView withStock(int stock) {
        return new StockRecordView(id, recordNo, productId, productCode, productName, quantity,
            operatorId, operatorName, remark, createdAt, type, supplierId, supplierName, reason, stock);
    }
}
