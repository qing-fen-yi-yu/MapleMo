package com.guilu.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import com.guilu.enums.AlertSeverityType;
import com.guilu.enums.AlertStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 告警事件记录表
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_event")
public class AlertEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警事件业务ID，全局唯一
     */
    @TableField("event_id")
    private String eventId;

    /**
     * 告警指纹，用于去重
     */
    @TableField("fingerprint")
    private String fingerprint;

    /**
     * 告警规则ID
     */
    @TableField("rule_id")
    private Long ruleId;

    /**
     * 产生告警的服务名称
     */
    @TableField("service_name")
    private String serviceName;

    /**
     * 产生告警的服务实例ID
     */
    @TableField("instance_id")
    private String instanceId;

    /**
     * 触发告警的指标名称
     */
    @TableField("metric_name")
    private String metricName;

    /**
     * 指标标签及维度信息
     */
    @TableField("labels_json")
    private String labelsJson;

    /**
     * 告警发生时的实际指标值
     */
    @TableField("value")
    private Double value;

    /**
     * 告警规则阈值
     */
    @TableField("threshold")
    private Double threshold;

    /**
     * 告警级别：info/warn/err
     */
    @TableField("severity")
    private AlertSeverityType severity;

    /**
     * 告警来源
     */
    @TableField("source")
    private String source;

    /**
     * 告警状态：0告警中，1已恢复，2已确认，3已关闭
     */
    @TableField("status")
    private AlertStatus status;

    /**
     * 告警首次触发时间
     */
    @TableField("fired_at")
    private LocalDateTime firedAt;

    /**
     * 告警恢复时间
     */
    @TableField("resolved_at")
    private LocalDateTime resolvedAt;

    /**
     * 告警持续时长，单位毫秒
     */
    @TableField("duration_ms")
    private Long durationMs;

    /**
     * 最近一次检测到该告警的时间
     */
    @TableField("last_seen_at")
    private LocalDateTime lastSeenAt;

    /**
     * 告警累计出现次数
     */
    @TableField("count")
    private Integer count;

    /**
     * 关联的链路ID
     */
    @TableField("trace_id")
    private String traceId;

    /**
     * 告警事件描述
     */
    @TableField("description")
    private String description;

    /**
     * 记录创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 记录最后更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;


}
