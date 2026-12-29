package com.guilu.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum EsQueryType {
    SCOREQUERY, BOOLQUERY, MATCH, EXACT, GEO;

    @JsonCreator
    public static EsQueryType from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        for (EsQueryType type : values()) {
            if (type.name().equalsIgnoreCase(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知查询类型: " + value);
    }
}
