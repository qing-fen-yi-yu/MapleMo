package com.guilu.controller;


import com.guilu.service.IAlertChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 规则-渠道配置表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/rule/channel")
@RequiredArgsConstructor
public class AlertRuleChannelController {
    private final IAlertChannelService channelService;
}
