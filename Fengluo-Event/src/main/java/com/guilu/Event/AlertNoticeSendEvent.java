package com.guilu.Event;

import org.springframework.context.ApplicationEvent;

public class AlertNoticeSendEvent extends ApplicationEvent {
    private Long channelId;
    private Long eventId;
    private String title;
    private String content;
    public AlertNoticeSendEvent(Object source) {
        super(source);
    }
}
