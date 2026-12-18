package com.guilu.mapper;

import com.guilu.domain.po.AlertRuleChannel;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 规则-渠道配置表 Mapper 接口
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
public interface AlertRuleChannelMapper extends BaseMapper<AlertRuleChannel> {

    void deleteByRuleIds(@Param("ruleIds") List<Long> ruleIds);
}
