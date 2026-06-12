package com.dispatch.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "dispatch_request")
public class DispatchRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String requestNo;
    private Long applicantId;
    private Long approverId;
    private LocalDateTime startTime;
    private String origin;
    private String destination;
    private Integer passengerCount;
    private String purpose;
    private String vehicleType;
    private String tripType;
    private LocalDateTime returnTime;
    private String status;
    private Boolean urgent;
    private String rejectReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime submittedAt;
}
