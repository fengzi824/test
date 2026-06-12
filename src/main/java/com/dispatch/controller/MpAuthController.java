package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/mp/auth")
@RequiredArgsConstructor
public class MpAuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return Result.ok(authService.mpLogin(body.get("code"), body.get("empNo")));
    }

    @PostMapping("/send-code")
    public Result<Void> sendCode(@RequestBody Map<String, String> body) {
        authService.sendBindCode(body.get("phone"));
        return Result.ok();
    }

    @PostMapping("/bind")
    public Result<Map<String, Object>> bind(@RequestBody Map<String, String> body) {
        return Result.ok(authService.bindEmployee(
                body.get("empNo"), body.get("phone"), body.get("code"), body.get("wxCode")));
    }

    @PostMapping("/phone-login")
    public Result<Map<String, Object>> phoneLogin(@RequestBody Map<String, String> body) {
        boolean devFallback = "true".equalsIgnoreCase(body.get("devFallback"));
        return Result.ok(authService.loginByPhone(body.get("phoneCode"), body.get("wxCode"), devFallback));
    }
}
