package com.guilu.domain.task;

import cn.hutool.core.convert.Convert;
import com.guilu.exception.BusinessException.TaskException;
import com.guilu.utils.JsonUtils;
import lombok.Getter;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 任务组执行上下文。
 * <p>
 * 任务方法可以将 {@code TaskGroupContext} 声明为最后一个参数，框架在调度时自动注入。
 * 单任务执行时注入空上下文；任务组执行时包含直接前置任务的返回值。
 */
@Getter
public class TaskGroupContext implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Long groupId;
    private final String taskId;
    private final Map<String, Object> predecessorResults;
    private volatile boolean cancelled;

    public TaskGroupContext(Long groupId, String taskId, Map<String, Object> predecessorResults) {
        this.groupId = groupId;
        this.taskId = taskId;
        this.predecessorResults = predecessorResults == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(predecessorResults));
    }

    public static TaskGroupContext empty() {
        return new TaskGroupContext(null, null, null);
    }

    public boolean hasResult(String taskName) {
        return predecessorResults.containsKey(taskName);
    }

    public Object getResult(String taskName) {
        return predecessorResults.get(taskName);
    }

    /**
     * 获取前置任务返回值并转换为目标类型。
     * 当前置任务返回 null 时返回 null；前置任务不存在时同样返回 null，
     * 需要严格校验请使用 {@link #getRequiredResult(String)}。
     */
    public <T> T getResult(String taskName, Class<T> type) {
        Object value = predecessorResults.get(taskName);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        if (value instanceof String text && !CharSequence.class.isAssignableFrom(type)) {
            try {
                return JsonUtils.toBean(text, type);
            } catch (Exception ignored) {
                // 非 JSON 字符串时继续尝试普通类型转换
            }
        }
        return Convert.convert(type, value);
    }

    /**
     * 获取前置任务返回值，前置任务不存在时抛出异常。
     */
    public Object getRequiredResult(String taskName) {
        if (!predecessorResults.containsKey(taskName)) {
            throw new TaskException("前置任务结果不存在: " + taskName);
        }
        return predecessorResults.get(taskName);
    }

    public void cancel() {
        this.cancelled = true;
    }
}
