package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.context.UserContext;
import com.dispatch.dto.AssignDTO;
import com.dispatch.service.DispatchRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dispatch")
@RequiredArgsConstructor
public class AdminDispatchController {

    private final DispatchRequestService dispatchRequestService;

    @GetMapping("/pending")
    public Result<List<Map<String, Object>>> pending() {
        return Result.ok(dispatchRequestService.listPendingDispatch());
    }

    @PostMapping("/assign")
    public Result<Map<String, Object>> assign(@Valid @RequestBody AssignDTO dto) {
        return Result.ok(dispatchRequestService.assign(dto, UserContext.getUserId()));
    }
}
