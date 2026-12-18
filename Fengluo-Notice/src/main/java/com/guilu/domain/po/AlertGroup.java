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
 * 告警分组
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("alert_group")
public class AlertGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 告警分组名称
     */
    @TableField("group_name")
    @NotNull
    private String groupName;

    /**
     * 告警分组说明
     */
    @TableField("description")
    private String description;

    /**
     * 告警分组状态：0禁用，1正常
     */
    @TableField("status")
    private Integer status;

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
