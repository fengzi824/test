package com.dispatch.service;

import com.dispatch.common.BusinessException;
import com.dispatch.entity.Driver;
import com.dispatch.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DriverService {

    private final DriverRepository driverRepository;

    public List<Driver> listAll() {
        return driverRepository.findAll();
    }

    public List<Driver> listActive() {
        return driverRepository.findByStatus("ACTIVE");
    }

    public Driver save(Driver driver) {
        if (driver.getId() == null) {
            driver.setCreatedAt(LocalDateTime.now());
        }
        driver.setUpdatedAt(LocalDateTime.now());
        return driverRepository.save(driver);
    }

    public void delete(Long id) {
        Driver d = driverRepository.findById(id).orElseThrow(() -> new BusinessException("司机不存在"));
        d.setStatus("INACTIVE");
        d.setUpdatedAt(LocalDateTime.now());
        driverRepository.save(d);
    }
}
