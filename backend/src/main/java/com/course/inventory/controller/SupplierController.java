package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.SupplierRequests;
import com.course.inventory.dto.StatusChange;
import com.course.inventory.service.SupplierService;
import com.course.inventory.vo.SupplierView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ApiResponse.Page<SupplierView>> list(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list(query));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SupplierView>> create(@Valid @RequestBody SupplierRequests.Write request) {
        return ApiResponse.created(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<SupplierView> update(@PathVariable String id, @Valid @RequestBody SupplierRequests.Write request) {
        return ApiResponse.ok(service.update(Queries.id(id), request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<SupplierView> status(@PathVariable String id, @Valid @RequestBody StatusChange request) {
        return ApiResponse.ok(service.setStatus(Queries.id(id), request.status()));
    }
}
