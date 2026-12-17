package com.guilu.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 规则-渠道配置表
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_rule_channel")
public class AlertRuleChannel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警规则ID
     */
    @TableField("rule_id")
    @NotNull(message = "规则Id关联禁止为空")
    private Long ruleId;

    /**
     * 告警渠道ID
     */
    @NotNull(message = "渠道Id配置禁止为空")
    @TableField("channel_id")
    private Long channelId;

    /**
     * 是否启用：0否，1是
     */
    @TableField("enabled")
    private Integer enabled;

    /**
     * 通知优先级
     */
    @TableField("sort")
    private Integer sort;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;


}
