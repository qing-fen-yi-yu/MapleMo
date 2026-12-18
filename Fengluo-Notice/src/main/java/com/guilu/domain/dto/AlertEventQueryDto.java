package com.guilu.domain.dto;

import com.guilu.domain.query.QueryPage;
import com.guilu.enums.AlertSeverityType;
import com.guilu.enums.AlertStatus;
import com.guilu.utils.queryUtil.QueryType;
import com.guilu.utils.queryUtil.annotations.FieldQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlertEventQueryDto extends QueryPage {
    private Long id;
    private Long ruleId;
    private String serviceName;
    private String instanceId;
    private String metricName;
    private String labelsJson;
    private Double value;
    private Double threshold;
    private AlertSeverityType severity;
    private AlertStatus status;
    private LocalDateTime firedAt;
    private LocalDateTime resolvedAt;
    private Long durationMs;
    private String traceId;
    @FieldQuery(queryName = "created_at",queryType = QueryType.GE)
    private LocalDateTime createdStart;
    @FieldQuery(queryName = "created_at",queryType = QueryType.LE)
    private LocalDateTime createdEnd;
}
