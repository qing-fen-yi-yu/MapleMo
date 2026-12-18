package com.guilu.domain.dto;

import com.guilu.domain.query.QueryPage;
import com.guilu.utils.queryUtil.QueryType;
import com.guilu.utils.queryUtil.annotations.FieldQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlertGroupQueryDto extends QueryPage{
    private Long id;
    private String groupName;
    @FieldQuery(queryType = QueryType.LIKE)
    private String description;
    private Integer status;
    private Long createdBy;
    private Long updatedBy;
    @FieldQuery(queryType = QueryType.GE,queryName = "created_at")
    private LocalDateTime createdStart;
    @FieldQuery(queryType = QueryType.LE,queryName = "created_at")
    private org.threeten.bp.LocalDateTime createdEnd;
    @FieldQuery(queryType = QueryType.GE,queryName = "updated_at")
    private LocalDateTime updatedStart;
    @FieldQuery(queryType = QueryType.LE,queryName = "updated_at")
    private LocalDateTime updatedEnd;
}
