package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.common.Queries;
import com.course.inventory.dto.StatusChange;
import com.course.inventory.dto.UserRequests;
import com.course.inventory.service.UserService;
import com.course.inventory.vo.UserView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ApiResponse.Page<UserView>> list(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list(query));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserView>> create(@Valid @RequestBody UserRequests.Create request) {
        return ApiResponse.created(service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserView> update(@PathVariable String id, @Valid @RequestBody UserRequests.Update request) {
        return ApiResponse.ok(service.update(Queries.id(id), request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<UserView> status(@PathVariable String id, @Valid @RequestBody StatusChange request) {
        return ApiResponse.ok(service.setStatus(Queries.id(id), request.status()));
    }

    @PutMapping("/{id}/password")
    public ApiResponse<Void> password(@PathVariable String id, @Valid @RequestBody UserRequests.Password request) {
        service.resetPassword(Queries.id(id), request);
        return ApiResponse.ok(null);
    }
}
