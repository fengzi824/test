package com.dispatch.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssignDTO {
    @NotNull
    private Long requestId;
    @NotNull
    private Long vehicleId;
    @NotNull
    private Long driverId;
    private String remark;
}
