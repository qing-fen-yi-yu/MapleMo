package com.guilu.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import com.guilu.enums.ChannelType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 告警渠道配置表
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_channel")
public class AlertChannel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警渠道名称
     */
    @TableField("channel_name")
    @NotNull
    private String channelName;

    /**
     * 告警渠道类型：飞书、钉钉、企业微信、邮件
     */
    @TableField("channel_type")
    @NotNull
    private ChannelType channelType;
    @TableField("webhook_url")
    private String webhookUrl;
    /**
     * 渠道配置参数
     */
    @TableField("config_json")
    @NotNull
    private String configJson;
    @TableField("timeout")
    private Integer timeout;

    /**
     * 是否启用：0否，1是
     */
    @TableField("enabled")
    private Integer enabled;

    /**
     * 告警渠道说明
     */
    @TableField("description")
    private String description;

    /**
     * 创建人用户ID
     */
    @TableField("created_by")
    private Long createdBy;

    /**
     * 修改人用户ID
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
