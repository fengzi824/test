package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.context.UserContext;
import com.dispatch.service.AuthService;
import com.dispatch.service.DispatchRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/mp/user")
@RequiredArgsConstructor
public class MpUserController {

    private final AuthService authService;
    private final DispatchRequestService dispatchRequestService;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.getMpProfile(UserContext.getUserId()));
    }

    @GetMapping("/pending-count")
    public Result<Integer> pendingCount() {
        Boolean isLeader = UserContext.get().get("isLeader", Boolean.class);
        if (!Boolean.TRUE.equals(isLeader)) {
            return Result.ok(0);
        }
        return Result.ok(dispatchRequestService.countPendingApprovals(UserContext.getUserId()));
    }
}
