package com.course.inventory.controller;

import com.course.inventory.common.ApiResponse;
import com.course.inventory.dto.StockRequests;
import com.course.inventory.security.SessionAccount;
import com.course.inventory.service.StockService;
import com.course.inventory.vo.StockRecordView;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!bootstrap")
@RequestMapping("/api")
public class StockController {

    private final StockService service;

    public StockController(StockService service) {
        this.service = service;
    }

    @GetMapping("/stock-in")
    public ApiResponse<ApiResponse.Page<StockRecordView>> incoming(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list("IN", query));
    }

    @GetMapping("/stock-out")
    public ApiResponse<ApiResponse.Page<StockRecordView>> outgoing(@RequestParam Map<String, String> query) {
        return ApiResponse.ok(service.list("OUT", query));
    }

    @PostMapping("/stock-in")
    public ResponseEntity<ApiResponse<StockRecordView>> receive(@Valid @RequestBody StockRequests.In request,
            @AuthenticationPrincipal SessionAccount account) {
        return ApiResponse.created(service.receive(request, account.id()));
    }

    @PostMapping("/stock-out")
    public ResponseEntity<ApiResponse<StockRecordView>> issue(@Valid @RequestBody StockRequests.Out request,
            @AuthenticationPrincipal SessionAccount account) {
        return ApiResponse.created(service.issue(request, account.id()));
    }
}
