package com.guilu.domain.dto.query;

import com.guilu.domain.query.QueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class TaskGroupQueryDto extends QueryPage {
    private Long groupId;
    private Integer status;
    private LocalDateTime groupCreateTimeStart;
    private LocalDateTime groupCreateTimeEnd;
    private Long relationId;
    private Long relationTaskId;
    private String dependencyTaskId;
}
