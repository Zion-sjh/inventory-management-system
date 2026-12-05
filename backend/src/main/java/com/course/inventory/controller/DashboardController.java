package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.service.DashboardService;
import com.course.inventory.vo.DashboardViews.CategorySlice;
import com.course.inventory.vo.DashboardViews.Daily;
import com.course.inventory.vo.DashboardViews.Summary;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public ApiResponse<Summary> summary() {
        return ApiResponse.ok(service.summary());
    }

    @GetMapping("/trends")
    public ApiResponse<List<Daily>> trends() {
        return ApiResponse.ok(service.trends());
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategorySlice>> categories() {
        return ApiResponse.ok(service.categories());
    }
}
