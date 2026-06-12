package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.entity.Driver;
import com.dispatch.service.DriverService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/drivers")
@RequiredArgsConstructor
public class AdminDriverController {

    private final DriverService driverService;

    @GetMapping
    public Result<List<Driver>> list() {
        return Result.ok(driverService.listAll());
    }

    @GetMapping("/active")
    public Result<List<Driver>> active() {
        return Result.ok(driverService.listActive());
    }

    @PostMapping
    public Result<Driver> save(@RequestBody Driver driver) {
        return Result.ok(driverService.save(driver));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        driverService.delete(id);
        return Result.ok();
    }
}
