package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.entity.MessageLog;
import com.dispatch.entity.SyncLog;
import com.dispatch.entity.SysUser;
import com.dispatch.service.SystemService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/system")
@RequiredArgsConstructor
public class AdminSystemController {

    private final SystemService systemService;

    @GetMapping("/teams-config")
    public Result<Map<String, String>> getTeamsConfig() {
        return Result.ok(systemService.getTeamsConfig());
    }

    @PostMapping("/teams-config")
    public Result<Void> saveTeamsConfig(@RequestBody Map<String, String> configs) {
        systemService.saveTeamsConfig(configs);
        return Result.ok();
    }

    @PostMapping("/sync/trigger")
    public Result<SyncLog> triggerSync() {
        return Result.ok(systemService.triggerOrgSync());
    }

    @GetMapping("/sync/logs")
    public Result<List<SyncLog>> syncLogs() {
        return Result.ok(systemService.listSyncLogs());
    }

    @GetMapping("/message-logs")
    public Result<List<MessageLog>> messageLogs(@RequestParam(required = false) String status) {
        return Result.ok(systemService.listMessageLogs(status));
    }

    @GetMapping("/users")
    public Result<List<SysUser>> users() {
        return Result.ok(systemService.listAdminUsers());
    }
}
