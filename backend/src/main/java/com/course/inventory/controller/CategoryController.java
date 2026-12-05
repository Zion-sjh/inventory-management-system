package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.CategoryRequests;
import com.course.inventory.service.CategoryService;
import com.course.inventory.vo.CategoryView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ApiResponse.Page<CategoryView>> list(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list(query));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryView>> create(@Valid @RequestBody CategoryRequests.Write request) {
        return ApiResponse.created(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CategoryView> update(@PathVariable String id, @Valid @RequestBody CategoryRequests.Update request) {
        return ApiResponse.ok(service.update(Queries.id(id), request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        service.delete(Queries.id(id));
        return ApiResponse.ok(null);
    }
}
