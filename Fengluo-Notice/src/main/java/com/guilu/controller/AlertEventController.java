package com.guilu.controller;


import com.guilu.service.IAlertEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 告警事件记录表 前端控制器
 * </p>
 *
 * @author 归鹭
 * @since 2026-12-13
 */
@RestController
@RequestMapping("/notice/alert/event")
@RequiredArgsConstructor
public class AlertEventController {
    private final IAlertEventService alertEventService;
}
