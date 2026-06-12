package com.dispatch.controller;

import com.dispatch.common.Result;
import com.dispatch.entity.Vehicle;
import com.dispatch.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
public class AdminVehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    public Result<List<Vehicle>> list() {
        return Result.ok(vehicleService.listAll());
    }

    @GetMapping("/available")
    public Result<List<Vehicle>> available() {
        return Result.ok(vehicleService.listAvailable());
    }

    @PostMapping
    public Result<Vehicle> save(@RequestBody Vehicle vehicle) {
        return Result.ok(vehicleService.save(vehicle));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        vehicleService.delete(id);
        return Result.ok();
    }
}
