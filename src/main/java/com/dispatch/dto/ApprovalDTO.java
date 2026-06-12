package com.dispatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApprovalDTO {
    @NotNull
    private Boolean approved;

    private String comment;

    private String channel = "MINIPROGRAM";
}
