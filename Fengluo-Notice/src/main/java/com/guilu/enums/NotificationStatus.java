package com.guilu.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

@Getter
public enum NotificationStatus {
    //待发送，发送中，发送成功，发送失败，重试耗尽
    PENDING(0),SENDING(1),SUCCESSFUL(2),FILED(3),RETRYFAILED(4);
    @EnumValue
    @JsonValue
    private final Integer status;
    NotificationStatus(Integer status) {
        this.status = status;
    }
}
