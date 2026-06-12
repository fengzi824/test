package com.dispatch.repository;

import com.dispatch.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByEmpNo(String empNo);
    Optional<Employee> findByWxOpenId(String wxOpenId);
    Optional<Employee> findByEmpNoAndPhone(String empNo, String phone);
    Optional<Employee> findByPhone(String phone);
    List<Employee> findByManagerId(Long managerId);
}
