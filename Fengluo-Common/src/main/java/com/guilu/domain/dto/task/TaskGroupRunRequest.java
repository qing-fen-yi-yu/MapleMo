package com.guilu.domain.dto.task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 任务组执行请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskGroupRunRequest implements Serializable {
    private static final long serialVersionUID = 1L;
    //map映射，key为当前的任务Id，val为前置任务Id
    private Map<String, List<String>> taskIds;
    private Long groupId;
    private Boolean test;
}
