package com.guilu.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;

import com.guilu.enums.ChannelType;
import com.guilu.enums.NotificationStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 告警通知发送记录表
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_notification")
public class AlertNotification implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警事件ID
     */
    @TableField("event_id")
    private Long eventId;

    /**
     * 告警渠道ID
     */
    @TableField("channel_id")
    private Long channelId;

    /**
     * 本次通知使用的渠道类型
     */
    @TableField("channel_type")
    private ChannelType channelType;

    /**
     * 通知接收目标
     */
    @TableField("receiver")
    private String receiver;

    /**
     * 通知标题
     */
    @TableField("title")
    private String title;

    /**
     * 通知正文内容
     */
    @TableField("content")
    private String content;

    /**
     * 通知状态：0待发送，1发送中，2发送成功，3发送失败，4重试耗尽
     */
    @TableField("status")
    private NotificationStatus status;

    /**
     * 当前已重试次数
     */
    @TableField("retry_count")
    private Integer retryCount;

    /**
     * 最大允许重试次数
     */
    @TableField("max_retry_count")
    private Integer maxRetryCount;

    /**
     * 重试计划时间
     */
    @TableField("next_retry_at")
    private LocalDateTime nextRetryAt;

    /**
     * 通知成功发送时间
     */
    @TableField("sent_at")
    private LocalDateTime sentAt;

    /**
     * 最近一次发送失败的错误信息
     */
    @TableField("error_message")
    private String errorMessage;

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
