package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "dispatch_assignment")
public class DispatchAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    private Long vehicleId;
    private Long driverId;
    private Long assignerId;
    private String remark;
    private LocalDateTime assignedAt;
}
