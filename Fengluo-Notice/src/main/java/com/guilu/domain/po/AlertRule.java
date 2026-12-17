package com.guilu.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalTime;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import com.guilu.enums.AlertSeverityType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 告警规则表
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_rule")
public class AlertRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警规则名称
     */
    @TableField("rule_name")
    @NotNull
    private String ruleName;

    /**
     * 监控指标类型
     */
    @TableField("metric_type")
    @NotNull
    private String metricType;

    /**
     * 告警条件表达式
     */
    @TableField("expression")
    @NotNull
    private String expression;

    /**
     * 条件持续满足多少秒后触发告警
     */
    @TableField("duration_seconds")
    private Integer durationSeconds;

    /**
     * 告警级别：info/warn/err
     */
    @TableField("severity")
    private AlertSeverityType severity;

    /**
     * 所属告警分组ID
     */
    @TableField("group_id")
    private Long groupId;

    /**
     * 是否启用该告警规则：0否，1是
     */
    @TableField("enabled")
    private Integer enabled;

    /**
     * 是否启用静默时间：0否，1是
     */
    @TableField("mute_enabled")
    private Integer muteEnabled;

    /**
     * 每日静默开始时间
     */
    @TableField("mute_start")
    private LocalTime muteStart;

    /**
     * 每日静默结束时间
     */
    @TableField("mute_end")
    private LocalTime muteEnd;

    /**
     * 同一告警重复通知的时间间隔，单位秒
     */
    @TableField("repeat_interval_seconds")
    private Integer repeatIntervalSeconds;

    /**
     * 最大重复通知次数，0表示不限制
     */
    @TableField("max_repeat_count")
    private Integer maxRepeatCount;

    /**
     * 告警规则说明
     */
    @TableField("description")
    private String description;

    /**
     * 创建人用户ID
     */
    @TableField("created_by")
    private Long createdBy;

    /**
     * 最后修改人用户ID
     */
    @TableField("updated_by")
    private Long updatedBy;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 最后修改时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;

    /**
     * 0未删除，1已删除
     */
    @TableField("deleted")
    private Integer deleted;


}
