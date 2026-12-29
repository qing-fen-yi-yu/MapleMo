package com.guilu.dto.EsMapping;

import com.guilu.annotations.esAnno.EsField;
import com.guilu.annotations.esAnno.EsIndex;
import com.guilu.constant.EsIndexConstants;
import com.guilu.enums.EsDataType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 任务调度日志映射记录。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EsIndex(EsIndexConstants.TASKDISPATCHLOG)
public class TaskDispatchLogMapping {
    @EsField(value = "id", type = EsDataType.LONG)
    private Long id;
    @EsField(value = "taskId", type = EsDataType.KEYWORD)
    private String taskId;
    @EsField(value = "groupId", type = EsDataType.KEYWORD)
    private String groupId;
    private String handler;
    private String serviceName;
    private String instanceConfig;
    private String triggerType;
    @EsField(value = "scheduledAt", type = EsDataType.DATE)
    private LocalDateTime scheduledAt;
    @EsField(value = "startTime", type = EsDataType.DATE)
    private LocalDateTime startTime;
    @EsField(value = "endTime", type = EsDataType.DATE)
    private LocalDateTime endTime;
    @EsField(value = "durationMs", type = EsDataType.LONG)
    private Long durationMs;
    @EsField(type = EsDataType.TEXT)
    private String durationRes;
    @EsField(type = EsDataType.INTEGER)
    private Integer status;
    @EsField(type = EsDataType.INTEGER)
    private Integer retryCount;
    private String traceId;
    @EsField(type = EsDataType.INTEGER)
    private Integer errorCode;
    @EsField(type = EsDataType.TEXT)
    private String errorMessage;
    @EsField(type = EsDataType.DATE)
    private LocalDateTime createdAt;
}
