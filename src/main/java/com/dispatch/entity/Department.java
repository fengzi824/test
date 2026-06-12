package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "department")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String deptCode;
    private String deptName;
    private Long parentId;
    private Long leaderId;
    private String teamsGroupId;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
