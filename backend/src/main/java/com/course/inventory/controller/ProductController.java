package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.ProductWrite;
import com.course.inventory.dto.StatusChange;
import com.course.inventory.service.ProductService;
import com.course.inventory.vo.ProductView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ApiResponse.Page<ProductView>> list(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list(query));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductView> find(@PathVariable String id) {
        return ApiResponse.ok(service.find(Queries.id(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductView>> create(@Valid @RequestBody ProductWrite request) {
        return ApiResponse.created(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductView> update(@PathVariable String id, @Valid @RequestBody ProductWrite request) {
        return ApiResponse.ok(service.update(Queries.id(id), request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<ProductView> status(@PathVariable String id, @Valid @RequestBody StatusChange request) {
        return ApiResponse.ok(service.setStatus(Queries.id(id), request.status()));
    }
}
