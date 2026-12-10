package com.guilu.domain.vo;

import com.guilu.domain.po.TaskGroupRelation;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TaskGroupDetailVO {
    private Long id;

    private String groupName;

    private String description;

    private Integer status;

    private String executionMode;

    private Long createdBy;

    private Long updatedBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;
    private List<TaskGroupRelation> TaskRelations;
}
