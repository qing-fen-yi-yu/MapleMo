package com.guilu.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TaskDto {
    @NotNull
    private String id;
    @NotNull
    private String service;
    private String instanceConfig;
}
