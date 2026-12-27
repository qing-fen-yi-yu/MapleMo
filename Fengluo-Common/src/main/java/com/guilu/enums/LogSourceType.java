package com.guilu.enums;

public enum LogSourceType {
    ES(0),PROMETHEUS(1);
    private final int val;
    LogSourceType(int val) {
        this.val = val;
    }
}
