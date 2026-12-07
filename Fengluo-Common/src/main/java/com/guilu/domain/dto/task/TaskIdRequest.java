package com.guilu.domain.dto.task;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 仅携带任务 ID 的请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskIdRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
}
