package com.guilu.domain.dto;

import com.guilu.domain.query.QueryPage;
import com.guilu.enums.ChannelType;
import com.guilu.utils.queryUtil.QueryType;
import com.guilu.utils.queryUtil.annotations.FieldQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知渠道分页查询配置
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AlertChannelPageQueryDTO extends QueryPage {
    @FieldQuery
    private Long id;
    @FieldQuery
    private String channelName;
    @FieldQuery
    private ChannelType channelType;
    @FieldQuery
    private Integer enabled;
    @FieldQuery(queryType = QueryType.GE,queryName = "created_at")
    private LocalDateTime createStartTime;
    @FieldQuery(queryType = QueryType.LE,queryName = "created_at")
    private LocalDateTime createEndTime;
    @FieldQuery(queryType = QueryType.GE,queryName = "updated_at")
    private LocalDateTime updateStartTime;
    @FieldQuery(queryType = QueryType.LE,queryName = "updated_at")
    private LocalDateTime updateEndTime;
    @FieldQuery
    private Long createdBy;
    @FieldQuery
    private Long updatedBy;
}
