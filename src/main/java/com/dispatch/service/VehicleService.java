package com.dispatch.service;

import com.dispatch.common.BusinessException;
import com.dispatch.entity.Vehicle;
import com.dispatch.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;

    public List<Vehicle> listAll() {
        return vehicleRepository.findAll();
    }

    public List<Vehicle> listAvailable() {
        return vehicleRepository.findByStatus("AVAILABLE");
    }

    public Vehicle save(Vehicle vehicle) {
        if (vehicle.getId() == null) {
            vehicle.setCreatedAt(LocalDateTime.now());
        }
        vehicle.setUpdatedAt(LocalDateTime.now());
        return vehicleRepository.save(vehicle);
    }

    public void delete(Long id) {
        Vehicle v = vehicleRepository.findById(id).orElseThrow(() -> new BusinessException("车辆不存在"));
        v.setStatus("DISABLED");
        v.setUpdatedAt(LocalDateTime.now());
        vehicleRepository.save(v);
    }
}
