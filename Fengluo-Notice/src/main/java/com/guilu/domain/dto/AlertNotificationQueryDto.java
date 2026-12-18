package com.guilu.domain.dto;

import com.guilu.domain.query.QueryPage;
import com.guilu.enums.ChannelType;
import com.guilu.enums.NotificationStatus;
import com.guilu.utils.queryUtil.QueryType;
import com.guilu.utils.queryUtil.annotations.FieldQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlertNotificationQueryDto extends QueryPage {
    private Long id;
    private Long eventId;
    private Long channelId;
    private ChannelType channelType;
    private String receiver;
    @FieldQuery(queryType =  QueryType.LIKE)
    private String title;
    @FieldQuery(queryType =  QueryType.LIKE)
    private String content;
    private NotificationStatus status;
    private Integer retryCount;
    private Integer maxRetryCount;
    private LocalDateTime nextRetryAt;
    private LocalDateTime sentAt;
    private String errorMessage;
    @FieldQuery(queryName = "created_at",queryType = QueryType.GE)
    private LocalDateTime createdStart;
    @FieldQuery(queryName = "created_at",queryType = QueryType.LE)
    private LocalDateTime createdEnd;
    @FieldQuery(queryName = "updated_at",queryType =  QueryType.GE)
    private LocalDateTime updatedStart;
    @FieldQuery(queryName = "updated_at",queryType = QueryType.LE)
    private LocalDateTime updatedEnd;
}
