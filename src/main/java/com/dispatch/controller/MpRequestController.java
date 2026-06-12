package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.context.UserContext;
import com.dispatch.dto.RequestFormDTO;
import com.dispatch.service.DispatchRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mp/requests")
@RequiredArgsConstructor
public class MpRequestController {

    private final DispatchRequestService dispatchRequestService;

    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) String status) {
        return Result.ok(dispatchRequestService.listMyRequests(UserContext.getUserId(), status));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(dispatchRequestService.getDetail(id, UserContext.getUserId(), "EMPLOYEE"));
    }

    @PostMapping
    public Result<Map<String, Object>> save(@Valid @RequestBody RequestFormDTO dto) {
        return Result.ok(dispatchRequestService.saveRequest(UserContext.getUserId(), dto));
    }

    @PutMapping("/{id}/withdraw")
    public Result<Map<String, Object>> withdraw(@PathVariable Long id) {
        return Result.ok(dispatchRequestService.withdraw(id, UserContext.getUserId()));
    }
}
