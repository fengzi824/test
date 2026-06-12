package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.dto.ApprovalDTO;
import com.dispatch.service.DispatchRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Teams Bot 审批回调（E4）
 */
@RestController
@RequestMapping("/api/teams/webhook")
@RequiredArgsConstructor
public class TeamsWebhookController {

    private final DispatchRequestService dispatchRequestService;

    @PostMapping("/approve")
    public Result<Map<String, Object>> teamsApprove(@RequestBody Map<String, Object> body) {
        Long requestId = Long.valueOf(body.get("requestId").toString());
        Long approverId = Long.valueOf(body.get("approverId").toString());
        ApprovalDTO dto = new ApprovalDTO();
        dto.setApproved(Boolean.TRUE.equals(body.get("approved")) || "true".equals(String.valueOf(body.get("approved"))));
        dto.setComment(body.get("comment") != null ? body.get("comment").toString() : null);
        dto.setChannel("TEAMS");
        return Result.ok(dispatchRequestService.approve(requestId, approverId, dto));
    }
}
