package com.guilu.domain.dto;

import com.guilu.domain.query.QueryPage;
import com.guilu.enums.AlertSeverityType;
import com.guilu.utils.queryUtil.QueryType;
import com.guilu.utils.queryUtil.annotations.FieldQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlertRulePageQueryDto extends QueryPage {
    private Long id;
    private String ruleName;
    private String metricType;
    private Long groupId;
    private Integer enabled;
    private Integer muteEnabled;
    private AlertSeverityType severityType;
    @FieldQuery(queryName = "created_by")
    private Integer createUserId;
    @FieldQuery(queryName = "updated_by")
    private Integer updateUserId;
    @FieldQuery(queryName = "created_at", queryType=QueryType.GE)
    private LocalDateTime createStartTime;
    @FieldQuery(queryName = "created_at", queryType=QueryType.LE)
    private LocalDateTime createEndTime;
    @FieldQuery(queryName = "updated_at", queryType=QueryType.GE)
    private LocalDateTime updateStartTime;
    @FieldQuery(queryName = "updated_at", queryType=QueryType.LE)
    private LocalDateTime updateEndTime;
}

