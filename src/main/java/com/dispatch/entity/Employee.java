package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "employee")
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String empNo;
    private String empName;
    private Long deptId;
    private Long managerId;
    private String phone;
    private String email;
    private String teamsUserId;
    private String wxOpenId;
    private String roles;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
