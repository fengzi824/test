package com.dispatch.controller;

import com.dispatch.common.BusinessException;
import com.dispatch.common.Result;
import com.dispatch.context.UserContext;
import com.dispatch.dto.ApprovalDTO;
import com.dispatch.service.DispatchRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mp/approvals")
@RequiredArgsConstructor
public class MpApprovalController {

    private final DispatchRequestService dispatchRequestService;

    @GetMapping("/pending")
    public Result<List<Map<String, Object>>> pending() {
        checkLeader();
        return Result.ok(dispatchRequestService.listPendingApprovals(UserContext.getUserId()));
    }

    @GetMapping("/done")
    public Result<List<Map<String, Object>>> done() {
        checkLeader();
        return Result.ok(dispatchRequestService.listDoneApprovals(UserContext.getUserId()));
    }

    @GetMapping("/{requestId}")
    public Result<Map<String, Object>> detail(@PathVariable Long requestId) {
        checkLeader();
        return Result.ok(dispatchRequestService.getDetail(requestId, UserContext.getUserId(), "LEADER"));
    }

    @PostMapping("/{requestId}")
    public Result<Map<String, Object>> approve(@PathVariable Long requestId, @Valid @RequestBody ApprovalDTO dto) {
        checkLeader();
        return Result.ok(dispatchRequestService.approve(requestId, UserContext.getUserId(), dto));
    }

    private void checkLeader() {
        Boolean isLeader = UserContext.get().get("isLeader", Boolean.class);
        if (!Boolean.TRUE.equals(isLeader)) {
            throw new BusinessException(403, "无审批权限");
        }
    }
}
