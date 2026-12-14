package com.guilu.controller;


import com.guilu.service.IAlertChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 告警渠道配置表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/alert-channel")
@RequiredArgsConstructor
public class AlertChannelController {
    private final IAlertChannelService alertChannelService;

}
