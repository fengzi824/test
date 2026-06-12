package com.dispatch.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RequestFormDTO {
    private Long id;

    @NotNull(message = "用车开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @NotBlank(message = "出发地不能为空")
    @Size(max = 200)
    private String origin;

    @NotBlank(message = "目的地不能为空")
    @Size(max = 200)
    private String destination;

    @NotNull(message = "乘车人数不能为空")
    @Min(1) @Max(50)
    private Integer passengerCount;

    @NotBlank(message = "用车事由不能为空")
    @Size(max = 500)
    private String purpose;

    @NotBlank(message = "车型需求不能为空")
    private String vehicleType;

    @NotBlank(message = "行程类型不能为空")
    private String tripType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime returnTime;

    private Boolean submit;

    /** 是否加急申请 */
    private Boolean urgent;
}