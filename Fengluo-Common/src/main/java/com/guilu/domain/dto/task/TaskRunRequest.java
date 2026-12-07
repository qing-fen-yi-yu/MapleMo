package com.guilu.domain.dto.task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 任务执行请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskRunRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
    /** null / true 表示只执行一次用于验证；false 表示加入调度 */
    private Boolean test;
}
