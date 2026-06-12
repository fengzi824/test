package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.service.DispatchRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/requests")
@RequiredArgsConstructor
public class AdminRequestController {

    private final DispatchRequestService dispatchRequestService;

    @GetMapping
    public Result<List<Map<String, Object>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(dispatchRequestService.listAllRequests(status, keyword, null, null));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(dispatchRequestService.getDetail(id, null, "ADMIN"));
    }
}
