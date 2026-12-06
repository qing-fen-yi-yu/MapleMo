package com.guilu.properties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerTaskProperties {
    private String clazz;
    private List<String> method;
    private boolean cancel = true;
}
