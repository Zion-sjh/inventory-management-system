package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.common.Queries;
import com.course.inventory.service.InventoryService;
import com.course.inventory.service.StockService;
import com.course.inventory.vo.InventoryView;
import com.course.inventory.vo.StockRecordView;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventory;
    private final StockService stock;

    public InventoryController(InventoryService inventory, StockService stock) {
        this.inventory = inventory;
        this.stock = stock;
    }

    @GetMapping
    public ApiResponse<ApiResponse.Page<InventoryView>> inventory(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(inventory.list(query, false));
    }

    @GetMapping("/warnings")
    public ApiResponse<ApiResponse.Page<InventoryView>> warnings(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(inventory.list(query, true));
    }

    @GetMapping("/{productId}/history")
    public ApiResponse<ApiResponse.Page<StockRecordView>> history(@PathVariable String productId, @RequestParam Map<String, String> query) {
        return ApiResponse.ok(stock.productHistory(Queries.id(productId), query));
    }
}
