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
public class TaskCancelRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
    //是否取消任务时移除该任务在业务层中的注册,true移除，false不移除
    private Boolean isRemove;
}
