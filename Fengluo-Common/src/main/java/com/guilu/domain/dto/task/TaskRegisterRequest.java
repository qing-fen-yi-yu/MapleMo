package com.guilu.domain.dto.task;

import com.guilu.enums.ConcurrencyType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 任务注册请求。
 * <p>
 * 不使用 {@code DispatchMFTask} 作为跨服务传输对象：它持有 Spring Bean、Scheduler、
 * Method 等不可序列化状态，接收端也无法据此重建执行目标。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskRegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务唯一 ID */
    private String taskId;
    /** 处理器标识，格式：beanName#methodName */
    private String handler;
    /** Cron 表达式 */
    private String cron;
    /** 任务参数，JSON 数组 */
    private String paramsJson;
    /** 调度器名称 */
    private String schedulerType;
    private ConcurrencyType concurrencyType;
}
